/*
 * Copyright 2010-2026 Australian Signals Directorate
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package au.gov.asd.tac.constellation.utilities.banner;

import au.gov.asd.tac.constellation.preferences.ApplicationPreferenceKeys;
import au.gov.asd.tac.constellation.utilities.color.ConstellationColor;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.awt.Color;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.prefs.PreferenceChangeEvent;
import java.util.prefs.Preferences;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import org.openide.util.NbPreferences;
import org.openide.util.lookup.ServiceProvider;

/**
 * Provides announcement messages read from a JSON file at a configurable URL (by default a file at the root of the
 * Constellation repository on GitHub).
 * <p>
 * Announcements are off unless enabled by the user in Setup, or forced on by the build/administrator configuration.
 * See {@link ApplicationPreferenceKeys#isAnnouncementsEnabled(Preferences)}. The file is read in the background, so
 * it never delays startup, and it is read again whenever the announcement settings change.
 * <p>
 * File format:
 * <pre>
 * {
 *   "announcements": [
 *     {
 *       "id": "2026-12-maintenance",
 *       "message": "System maintenance scheduled for 12 December, 6pm.",
 *       "background": "#B00020",
 *       "foreground": "#FFFFFF",
 *       "important": true,
 *       "link": "https://github.com/constellation-app/constellation/issues/1",
 *       "expires": "2026-12-13"
 *     }
 *   ]
 * }
 * </pre>
 * Only {@code message} is required. {@code id} defaults to the message text, colors default to amber/black,
 * {@code important} defaults to false, and an entry is no longer shown after its {@code expires} date. Only http and
 * https links are used.
 *
 * @author daceiankelly
 */
@ServiceProvider(service = BannerProvider.class, position = 100)
public class AnnouncementBannerProvider implements BannerProvider {

    private static final Logger LOGGER = Logger.getLogger(AnnouncementBannerProvider.class.getName());

    static final int TIMEOUT_MILLIS = 5000;
    static final int MAX_FILE_BYTES = 64 * 1024;

    private static final ObjectMapper MAPPER = new ObjectMapper();

    /**
     * Reads the content at a URL.
     */
    @FunctionalInterface
    interface Fetcher {

        String fetch(String url) throws IOException;
    }

    private final Preferences prefs;
    private final Fetcher fetcher;
    private final Executor executor;
    private final Supplier<LocalDate> today;
    private final List<ChangeListener> listeners = new CopyOnWriteArrayList<>();
    private volatile List<BannerMessage> messages = Collections.emptyList();
    private boolean started = false;

    public AnnouncementBannerProvider() {
        this(NbPreferences.forModule(ApplicationPreferenceKeys.class), AnnouncementBannerProvider::read,
                Executors.newSingleThreadExecutor(r -> {
                    final Thread t = new Thread(r, "Announcement Banner Loader");
                    t.setDaemon(true);
                    return t;
                }), LocalDate::now);
    }

    AnnouncementBannerProvider(final Preferences prefs, final Fetcher fetcher, final Executor executor, final Supplier<LocalDate> today) {
        this.prefs = prefs;
        this.fetcher = fetcher;
        this.executor = executor;
        this.today = today;
    }

    @Override
    public List<BannerMessage> getMessages() {
        start();
        return messages;
    }

    @Override
    public void addChangeListener(final ChangeListener listener) {
        listeners.add(listener);
        start();
    }

    @Override
    public void removeChangeListener(final ChangeListener listener) {
        listeners.remove(listener);
    }

    /**
     * Load the announcements the first time they are needed, and reload them whenever the settings change.
     */
    private synchronized void start() {
        if (!started) {
            started = true;
            prefs.addPreferenceChangeListener(this::preferenceChange);
            refresh();
        }
    }

    private void preferenceChange(final PreferenceChangeEvent evt) {
        if (ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED.equals(evt.getKey())
                || ApplicationPreferenceKeys.ANNOUNCEMENTS_URL.equals(evt.getKey())) {
            refresh();
        }
    }

    /**
     * Reload the announcements in the background, then notify listeners.
     */
    void refresh() {
        executor.execute(() -> {
            messages = load();
            final ChangeEvent event = new ChangeEvent(this);
            for (final ChangeListener listener : listeners) {
                listener.stateChanged(event);
            }
        });
    }

    /**
     * Load the announcements now, on the calling thread.
     *
     * @return The announcements to show, or an empty list if announcements are disabled or cannot be read.
     */
    List<BannerMessage> load() {
        if (!ApplicationPreferenceKeys.isAnnouncementsEnabled(prefs)) {
            return Collections.emptyList();
        }
        final String url = ApplicationPreferenceKeys.getAnnouncementsUrl(prefs);
        try {
            return parse(fetcher.fetch(url), today.get());
        } catch (final IOException | RuntimeException ex) {
            LOGGER.log(Level.INFO, "Unable to load announcements from {0}: {1}", new Object[]{url, ex.getMessage()});
            return Collections.emptyList();
        }
    }

    /**
     * Read the content at a URL (http, https or file), with timeouts and a size limit.
     *
     * @param url The URL to read.
     * @return The content as UTF-8 text.
     * @throws IOException if the content cannot be read.
     */
    static String read(final String url) throws IOException {
        final URLConnection connection;
        try {
            connection = new URI(url.trim()).toURL().openConnection();
        } catch (final URISyntaxException | IllegalArgumentException ex) {
            throw new IOException("Invalid announcements URL: " + url, ex);
        }
        connection.setConnectTimeout(TIMEOUT_MILLIS);
        connection.setReadTimeout(TIMEOUT_MILLIS);
        connection.setUseCaches(false);
        if (connection instanceof HttpURLConnection http) {
            http.setRequestProperty("Accept", "application/json");
            final int code = http.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                http.disconnect();
                throw new IOException("HTTP " + code);
            }
        }
        try (final InputStream in = connection.getInputStream()) {
            final byte[] bytes = in.readNBytes(MAX_FILE_BYTES + 1);
            if (bytes.length > MAX_FILE_BYTES) {
                throw new IOException("Announcements file is larger than " + MAX_FILE_BYTES + " bytes");
            }
            return new String(bytes, StandardCharsets.UTF_8);
        }
    }

    /**
     * Parse an announcements file. Invalid entries are skipped.
     *
     * @param json The file content: an object with an "announcements" array, or just the array.
     * @param today Today's date, used to skip expired announcements.
     * @return The valid, unexpired announcements in file order.
     * @throws IOException if the content is not valid JSON.
     */
    static List<BannerMessage> parse(final String json, final LocalDate today) throws IOException {
        final JsonNode root = MAPPER.readTree(json);
        if (root == null) {
            return Collections.emptyList();
        }
        final JsonNode entries = root.isArray() ? root : root.path("announcements");
        if (!entries.isArray()) {
            return Collections.emptyList();
        }

        final List<BannerMessage> result = new ArrayList<>();
        for (final JsonNode entry : entries) {
            final BannerMessage message = parseEntry(entry, today);
            if (message != null) {
                result.add(message);
            }
        }
        return Collections.unmodifiableList(result);
    }

    private static BannerMessage parseEntry(final JsonNode entry, final LocalDate today) {
        if (!entry.isObject()) {
            return null;
        }
        final String text = text(entry, "message");
        if (text == null) {
            return null;
        }

        final String expires = text(entry, "expires");
        if (expires != null) {
            try {
                if (today.isAfter(LocalDate.parse(expires))) {
                    return null;
                }
            } catch (final DateTimeParseException ex) {
                LOGGER.log(Level.WARNING, "Ignoring invalid announcement expiry date ''{0}''", expires);
            }
        }

        return new BannerMessage(
                text(entry, "id"),
                // keep each announcement to a single line
                text.replaceAll("\\s+", " "),
                parseColor(text(entry, "background"), BannerMessage.DEFAULT_BACKGROUND),
                parseColor(text(entry, "foreground"), BannerMessage.DEFAULT_FOREGROUND),
                entry.path("important").asBoolean(false),
                parseLink(text(entry, "link")));
    }

    private static String text(final JsonNode entry, final String field) {
        final JsonNode node = entry.get(field);
        if (node == null || !node.isValueNode() || node.isNull()) {
            return null;
        }
        final String value = node.asText().trim();
        return value.isEmpty() ? null : value;
    }

    /**
     * Parse a link, accepting only absolute http and https URLs.
     *
     * @param value The link.
     * @return The link, or null if it is missing or not allowed.
     */
    static URI parseLink(final String value) {
        if (value == null) {
            return null;
        }
        try {
            final URI uri = new URI(value);
            final String scheme = uri.getScheme();
            if (uri.getHost() != null && ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) {
                return uri;
            }
        } catch (final URISyntaxException ex) {
            // fall through to the warning below
        }
        LOGGER.log(Level.WARNING, "Ignoring announcement link ''{0}'': only http and https links are allowed", value);
        return null;
    }

    /**
     * Parse a color given as hex (#RRGGBB or 0xRRGGBB) or a Constellation color name (e.g. Red).
     *
     * @param value The color.
     * @param defaultColor The color to use if the value is missing or invalid.
     * @return The parsed color, or defaultColor.
     */
    static Color parseColor(final String value, final Color defaultColor) {
        if (value == null || value.isBlank()) {
            return defaultColor;
        }
        final String trimmed = value.trim();
        try {
            return Color.decode(trimmed);
        } catch (final NumberFormatException ex) {
            // not a hex value, try a named color below
        }
        try {
            final ConstellationColor named = ConstellationColor.getColorValue(trimmed);
            if (named != null) {
                return named.getJavaColor();
            }
        } catch (final RuntimeException ex) {
            // fall through to the warning below
        }
        LOGGER.log(Level.WARNING, "Invalid announcement color ''{0}'', using default", trimmed);
        return defaultColor;
    }
}
