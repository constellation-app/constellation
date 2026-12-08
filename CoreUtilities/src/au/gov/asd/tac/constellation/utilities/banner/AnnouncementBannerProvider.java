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
import au.gov.asd.tac.constellation.utilities.BrandingUtilities;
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
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import org.openide.util.NbPreferences;
import org.openide.util.lookup.ServiceProvider;

/**
 * Provides announcements read from JSON files.
 * <p>
 * There are two sets of announcements (see {@link ApplicationPreferenceKeys}):
 * <ul>
 * <li>General announcements, by default from {@code announcements.json} at the root of the Constellation repository
 * on GitHub. On by default; the user can turn them off or change the URL in the options.</li>
 * <li>Admin announcements, from the URL or file path set with {@code -J-Dconstellation.admin.announcements.url}.
 * Always shown when configured.</li>
 * </ul>
 * Both sets are shown together (admin first when priorities are equal), unless
 * {@code -J-Dconstellation.combined.announcements=false}, in which case only the admin announcements are shown when
 * there are any. The files are read in the background, so they never delay startup, and are read again whenever the
 * announcement settings change.
 * <p>
 * File format:
 * <pre>
 * {
 *   "announcements": [
 *     {
 *       "id": "2026-12-maintenance",
 *       "message": "System maintenance scheduled for 12 December, 6pm. See details",
 *       "background": "#B00020",
 *       "foreground": "#FFFFFF",
 *       "priority": 1,
 *       "link": "https://github.com/constellation-app/constellation/issues/1",
 *       "linkText": "details",
 *       "startDate": "2026-12-01",
 *       "endDate": "2026-12-12",
 *       "startVersion": "3.5",
 *       "endVersion": "3.8"
 *     }
 *   ]
 * }
 * </pre>
 * Only {@code message} is required:
 * <ul>
 * <li>{@code id} defaults to the message text, and is used to remember dismissals.</li>
 * <li>Colors are hex ({@code #RRGGBB}) or Constellation color names, and default to amber/black.</li>
 * <li>{@code priority} is 1 (highest, cannot be dismissed) or more, and defaults to
 * {@value BannerMessage#DEFAULT_PRIORITY}.</li>
 * <li>{@code link} (http or https only) is opened in the web browser when the link text is clicked. If
 * {@code linkText} is part of the message, only that part is the link; otherwise it is added to the end of the
 * message ({@value BannerMessage#DEFAULT_LINK_TEXT} if not given).</li>
 * <li>{@code startDate} and {@code endDate} (yyyy-mm-dd, inclusive) limit when the announcement is shown.</li>
 * <li>{@code startVersion} and {@code endVersion} (inclusive) limit which versions show the announcement. Versions
 * are compared using the parts given, so an {@code endVersion} of 3.8 includes 3.8.2. Development builds show every
 * announcement, unless {@code -J-Dconstellation.announcements.devTestVersion=...} gives a version to test with.</li>
 * </ul>
 * An announcement with an invalid date or version is not shown.
 *
 * @author daceiankelly
 */
@ServiceProvider(service = BannerProvider.class, position = 100)
public class AnnouncementBannerProvider implements BannerProvider {

    private static final Logger LOGGER = Logger.getLogger(AnnouncementBannerProvider.class.getName());

    static final int TIMEOUT_MILLIS = 5000;
    static final int MAX_FILE_BYTES = 64 * 1024;

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Pattern VERSION_PATTERN = Pattern.compile("^[vV]?(\\d+(?:\\.\\d+)*)");
    private static final Pattern WINDOWS_DRIVE_PATTERN = Pattern.compile("^[a-zA-Z]:[\\\\/].*");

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
    private final Supplier<String> version;
    private final List<ChangeListener> listeners = new CopyOnWriteArrayList<>();
    private volatile List<BannerMessage> messages = Collections.emptyList();
    private boolean started = false;

    public AnnouncementBannerProvider() {
        this(NbPreferences.forModule(ApplicationPreferenceKeys.class), AnnouncementBannerProvider::read,
                Executors.newSingleThreadExecutor(r -> {
                    final Thread t = new Thread(r, "Announcement Banner Loader");
                    t.setDaemon(true);
                    return t;
                }), LocalDate::now, BrandingUtilities::getApplicationVersion);
    }

    AnnouncementBannerProvider(final Preferences prefs, final Fetcher fetcher, final Executor executor,
            final Supplier<LocalDate> today, final Supplier<String> version) {
        this.prefs = prefs;
        this.fetcher = fetcher;
        this.executor = executor;
        this.today = today;
        this.version = version;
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
     * @return The admin announcements followed by the general announcements, or only the admin announcements if
     * combining is turned off and there are any. Empty if there are none or they cannot be read.
     */
    List<BannerMessage> load() {
        final String adminUrl = ApplicationPreferenceKeys.getAdminAnnouncementsUrl();
        final List<BannerMessage> admin = adminUrl == null ? Collections.emptyList() : loadFrom(adminUrl);
        if (!admin.isEmpty() && !ApplicationPreferenceKeys.isCombinedAnnouncements()) {
            return admin;
        }

        final List<BannerMessage> general = ApplicationPreferenceKeys.isAnnouncementsEnabled(prefs)
                ? loadFrom(ApplicationPreferenceKeys.getAnnouncementsUrl(prefs))
                : Collections.emptyList();

        final List<BannerMessage> all = new ArrayList<>(admin);
        all.addAll(general);
        return Collections.unmodifiableList(all);
    }

    private List<BannerMessage> loadFrom(final String url) {
        try {
            return parse(fetcher.fetch(url), today.get(),
                    getEffectiveVersion(version.get(), ApplicationPreferenceKeys.getAnnouncementsDevTestVersion()));
        } catch (final IOException | RuntimeException ex) {
            LOGGER.log(Level.INFO, "Unable to load announcements from {0}: {1}", new Object[]{url, ex.getMessage()});
            return Collections.emptyList();
        }
    }

    /**
     * Turn a URL or a file path into a URI.
     *
     * @param location An http, https or file URL, or a file path (e.g. C:\announcements.json or
     * \\server\share\announcements.json).
     * @return The URI.
     * @throws IOException if the location is not valid.
     */
    static URI toUri(final String location) throws IOException {
        final String trimmed = location.trim();
        try {
            if (WINDOWS_DRIVE_PATTERN.matcher(trimmed).matches() || trimmed.startsWith("\\\\") || trimmed.startsWith("/")) {
                return Path.of(trimmed).toUri();
            }
            final URI uri = new URI(trimmed);
            if (uri.getScheme() == null) {
                return Path.of(trimmed).toUri();
            }
            return uri;
        } catch (final URISyntaxException | InvalidPathException ex) {
            throw new IOException("Invalid announcements location: " + location, ex);
        }
    }

    /**
     * Read the content at a URL or file path, with timeouts and a size limit.
     *
     * @param location The URL (http, https or file) or file path to read.
     * @return The content as UTF-8 text.
     * @throws IOException if the content cannot be read.
     */
    static String read(final String location) throws IOException {
        final URLConnection connection;
        try {
            connection = toUri(location).toURL().openConnection();
        } catch (final IllegalArgumentException ex) {
            throw new IOException("Invalid announcements location: " + location, ex);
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
     * Parse an announcements file. Invalid entries, and entries outside their dates or versions, are skipped.
     *
     * @param json The file content: an object with an "announcements" array, or just the array.
     * @param today Today's date.
     * @param currentVersion The running application version, or null if unknown (shows every version).
     * @return The announcements to show, in file order.
     * @throws IOException if the content is not valid JSON.
     */
    static List<BannerMessage> parse(final String json, final LocalDate today, final String currentVersion) throws IOException {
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
            final BannerMessage message = parseEntry(entry, today, currentVersion);
            if (message != null) {
                result.add(message);
            }
        }
        return Collections.unmodifiableList(result);
    }

    private static BannerMessage parseEntry(final JsonNode entry, final LocalDate today, final String currentVersion) {
        if (!entry.isObject()) {
            return null;
        }
        final String text = text(entry, "message");
        if (text == null) {
            return null;
        }
        if (!isWithinDates(text(entry, "startDate"), text(entry, "endDate"), today)
                || !isWithinVersions(text(entry, "startVersion"), text(entry, "endVersion"), currentVersion)) {
            return null;
        }

        return new BannerMessage(
                text(entry, "id"),
                // keep each announcement to a single line
                text.replaceAll("\\s+", " "),
                parseColor(text(entry, "background"), BannerMessage.DEFAULT_BACKGROUND),
                parseColor(text(entry, "foreground"), BannerMessage.DEFAULT_FOREGROUND),
                parsePriority(entry.get("priority")),
                parseLink(text(entry, "link")),
                text(entry, "linkText"));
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
     * Whether today is within the (inclusive) start and end dates.
     *
     * @param startDate The first date to show the announcement (yyyy-mm-dd), or null for no start.
     * @param endDate The last date to show the announcement (yyyy-mm-dd), or null for no end.
     * @param today Today's date.
     * @return true if the announcement should be shown today; false if not, or if a date is invalid.
     */
    static boolean isWithinDates(final String startDate, final String endDate, final LocalDate today) {
        try {
            return (startDate == null || !today.isBefore(LocalDate.parse(startDate)))
                    && (endDate == null || !today.isAfter(LocalDate.parse(endDate)));
        } catch (final DateTimeParseException ex) {
            LOGGER.log(Level.WARNING, "Skipping announcement with an invalid date: {0}", ex.getParsedString());
            return false;
        }
    }

    /**
     * Whether the running version is within the (inclusive) start and end versions. Versions are compared using the
     * parts given in the start or end version, so an end version of 3.8 includes 3.8.2.
     *
     * @param startVersion The first version to show the announcement on, or null for no start.
     * @param endVersion The last version to show the announcement on, or null for no end.
     * @param currentVersion The running version (e.g. v3.5.0-rc1), or null if unknown.
     * @return true if the announcement should be shown; always true for development builds (no release version);
     * false if a start or end version is invalid.
     */
    static boolean isWithinVersions(final String startVersion, final String endVersion, final String currentVersion) {
        if (startVersion == null && endVersion == null) {
            return true;
        }
        final int[] start = startVersion == null ? null : parseVersion(startVersion);
        final int[] end = endVersion == null ? null : parseVersion(endVersion);
        if ((startVersion != null && start == null) || (endVersion != null && end == null)) {
            LOGGER.log(Level.WARNING, "Skipping announcement with an invalid version: {0} - {1}", new Object[]{startVersion, endVersion});
            return false;
        }
        final int[] current = currentVersion == null ? null : parseVersion(currentVersion);
        if (current == null) {
            // development builds have no release version, so show everything
            return true;
        }
        return (start == null || compareVersions(current, start) >= 0)
                && (end == null || compareVersions(current, end) <= 0);
    }

    /**
     * The version to choose announcements for. Release builds use their own version. Development builds (no release
     * version) use the dev test version if one is set, so the announcements for that version can be tested; otherwise
     * they keep no version, which shows every announcement.
     *
     * @param applicationVersion The running application version, e.g. v3.5.0, or "(under development)".
     * @param devTestVersion The version set with {@code constellation.announcements.devTestVersion}, or null.
     * @return The version to compare announcements with.
     */
    static String getEffectiveVersion(final String applicationVersion, final String devTestVersion) {
        final boolean releaseBuild = applicationVersion != null && parseVersion(applicationVersion) != null;
        if (releaseBuild || devTestVersion == null || devTestVersion.isBlank()) {
            return applicationVersion;
        }
        if (parseVersion(devTestVersion) == null) {
            LOGGER.log(Level.WARNING, "Ignoring invalid announcements dev test version: {0}", devTestVersion);
            return applicationVersion;
        }
        return devTestVersion.trim();
    }

    /**
     * Parse the numbers from a version such as 3.5, v3.5.0 or v3.5.0-rc1.
     *
     * @param version The version.
     * @return The version numbers, or null if it does not start with a version number.
     */
    static int[] parseVersion(final String version) {
        final Matcher matcher = VERSION_PATTERN.matcher(version.trim());
        if (!matcher.find()) {
            return null;
        }
        final String[] parts = matcher.group(1).split("\\.");
        final int[] numbers = new int[parts.length];
        try {
            for (int i = 0; i < parts.length; i++) {
                numbers[i] = Integer.parseInt(parts[i]);
            }
        } catch (final NumberFormatException ex) {
            return null;
        }
        return numbers;
    }

    /**
     * Compare a version with a limit, using only as many parts as the limit has.
     *
     * @return negative, zero or positive as the version is before, within or after the limit.
     */
    private static int compareVersions(final int[] version, final int[] limit) {
        for (int i = 0; i < limit.length; i++) {
            final int part = i < version.length ? version[i] : 0;
            if (part != limit[i]) {
                return Integer.compare(part, limit[i]);
            }
        }
        return 0;
    }

    /**
     * Parse a priority, given as a number or a numeric string.
     *
     * @param node The priority value.
     * @return The priority (at least 1), or {@link BannerMessage#DEFAULT_PRIORITY} if missing or invalid.
     */
    static int parsePriority(final JsonNode node) {
        if (node == null || node.isNull()) {
            return BannerMessage.DEFAULT_PRIORITY;
        }
        if (node.canConvertToInt() && node.isIntegralNumber()) {
            return Math.max(BannerMessage.HIGHEST_PRIORITY, node.asInt());
        }
        if (node.isTextual()) {
            try {
                return Math.max(BannerMessage.HIGHEST_PRIORITY, Integer.parseInt(node.asText().trim()));
            } catch (final NumberFormatException ex) {
                // fall through to the warning below
            }
        }
        LOGGER.log(Level.WARNING, "Invalid announcement priority ''{0}'', using {1}", new Object[]{node, BannerMessage.DEFAULT_PRIORITY});
        return BannerMessage.DEFAULT_PRIORITY;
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
