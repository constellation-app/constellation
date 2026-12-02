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
import java.awt.Color;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertThrows;
import static org.testng.Assert.assertTrue;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * Tests for {@link AnnouncementBannerProvider}.
 *
 * @author daceiankelly
 */
public class AnnouncementBannerProviderNGTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 2);
    private static final String CONFIG_URL = "https://intranet.example/announcements.json";
    private static final String USER_URL = "https://user.example/announcements.json";

    private static final String ONE = """
            {"announcements": [
              {"id": "release", "message": "Constellation version 1000 is now available!"}
            ]}
            """;

    private static final String THREE = """
            {"announcements": [
              {"id": "release", "message": "Constellation version 1000 is now available!", "background": "#0B6E3A", "foreground": "#FFFFFF"},
              {"id": "issue", "message": "Issue identified with a function, see link for details", "important": true, "link": "https://github.com/constellation-app/constellation/issues/1"},
              {"id": "maintenance", "message": "System maintenance scheduled for 12 December", "background": "Red", "foreground": "White"}
            ]}
            """;

    private Preferences prefs;
    private List<String> fetchedUrls;
    private String content;

    @BeforeMethod
    public void setUpMethod() {
        System.clearProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED_PROPERTY);
        System.clearProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_URL_PROPERTY);
        prefs = Preferences.userRoot().node("constellation-test-announcement-provider-" + UUID.randomUUID());
        fetchedUrls = new ArrayList<>();
        content = ONE;
    }

    @AfterMethod
    public void tearDownMethod() throws BackingStoreException {
        System.clearProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED_PROPERTY);
        System.clearProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_URL_PROPERTY);
        prefs.removeNode();
    }

    /**
     * A provider that runs in the calling thread and serves {@link #content} instead of reading a URL.
     */
    private AnnouncementBannerProvider provider() {
        return new AnnouncementBannerProvider(prefs, url -> {
            fetchedUrls.add(url);
            return content;
        }, Runnable::run, () -> TODAY);
    }

    // ---- on / off ----

    @Test
    public void offByDefaultShowsNothingAndNeverFetches() {
        assertTrue(provider().load().isEmpty());
        assertTrue(fetchedUrls.isEmpty(), "nothing should be fetched when announcements are off");
    }

    @Test
    public void userTurnedOffShowsNothing() {
        prefs.putBoolean(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED, false);
        assertTrue(provider().load().isEmpty());
        assertTrue(fetchedUrls.isEmpty());
    }

    @Test
    public void userTurnedOnFetchesDefaultGithubUrl() {
        prefs.putBoolean(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED, true);
        assertEquals(provider().load().size(), 1);
        assertEquals(fetchedUrls, List.of(ApplicationPreferenceKeys.ANNOUNCEMENTS_URL_DEFAULT));
    }

    @Test
    public void userTurnedOnFetchesUserUrl() {
        prefs.putBoolean(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED, true);
        prefs.put(ApplicationPreferenceKeys.ANNOUNCEMENTS_URL, USER_URL);
        provider().load();
        assertEquals(fetchedUrls, List.of(USER_URL));
    }

    @Test
    public void configOnShowsAnnouncementsEvenWhenUserTurnedOff() {
        System.setProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED_PROPERTY, "true");
        prefs.putBoolean(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED, false);
        assertEquals(provider().load().size(), 1);
    }

    @Test
    public void configOnUsesConfigUrlNotUserUrl() {
        System.setProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED_PROPERTY, "true");
        System.setProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_URL_PROPERTY, CONFIG_URL);
        prefs.put(ApplicationPreferenceKeys.ANNOUNCEMENTS_URL, USER_URL);
        provider().load();
        assertEquals(fetchedUrls, List.of(CONFIG_URL));
    }

    @Test
    public void configOffUserOnShowsAnnouncements() {
        System.setProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED_PROPERTY, "false");
        prefs.putBoolean(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED, true);
        assertEquals(provider().load().size(), 1);
    }

    // ---- number of banners ----

    @Test
    public void oneAnnouncement() {
        prefs.putBoolean(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED, true);
        final List<BannerMessage> messages = provider().load();
        assertEquals(messages.size(), 1);
        final BannerMessage message = messages.get(0);
        assertEquals(message.getId(), "release");
        assertEquals(message.getText(), "Constellation version 1000 is now available!");
        assertEquals(message.getBackground(), BannerMessage.DEFAULT_BACKGROUND);
        assertEquals(message.getForeground(), BannerMessage.DEFAULT_FOREGROUND);
        assertFalse(message.isImportant());
        assertNull(message.getLink());
    }

    @Test
    public void threeAnnouncementsWithColorsAndImportance() {
        prefs.putBoolean(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED, true);
        content = THREE;
        final List<BannerMessage> messages = provider().load();
        assertEquals(messages.size(), 3);

        // file order is kept here; the banner puts important messages first
        assertEquals(messages.get(0).getId(), "release");
        assertEquals(messages.get(0).getBackground(), new Color(0x0B, 0x6E, 0x3A));
        assertEquals(messages.get(0).getForeground(), Color.WHITE);
        assertFalse(messages.get(0).isImportant());

        assertEquals(messages.get(1).getId(), "issue");
        assertTrue(messages.get(1).isImportant());
        assertEquals(messages.get(1).getLink(), URI.create("https://github.com/constellation-app/constellation/issues/1"));

        assertEquals(messages.get(2).getId(), "maintenance");
        assertEquals(messages.get(2).getBackground().getRed(), 255);
        assertEquals(messages.get(2).getBackground().getGreen(), 0);
        assertEquals(messages.get(2).getForeground(), Color.WHITE);
    }

    @Test
    public void moreThanThreeAreAllReturnedForTheBannerToLimit() throws IOException {
        final StringBuilder json = new StringBuilder("[");
        for (int i = 1; i <= 5; i++) {
            json.append(i > 1 ? "," : "").append("{\"id\":\"a").append(i).append("\",\"message\":\"Message ").append(i).append("\"}");
        }
        json.append(']');
        assertEquals(AnnouncementBannerProvider.parse(json.toString(), TODAY).size(), 5);
    }

    @Test
    public void emptyFileShowsNothing() throws IOException {
        assertTrue(AnnouncementBannerProvider.parse("{\"announcements\": []}", TODAY).isEmpty());
        assertTrue(AnnouncementBannerProvider.parse("{}", TODAY).isEmpty());
        assertTrue(AnnouncementBannerProvider.parse("", TODAY).isEmpty());
    }

    // ---- file content ----

    @Test
    public void topLevelArrayIsAccepted() throws IOException {
        assertEquals(AnnouncementBannerProvider.parse("[{\"message\": \"Merry Christmas!\"}]", TODAY).size(), 1);
    }

    @Test
    public void missingIdDefaultsToMessage() throws IOException {
        final BannerMessage message = AnnouncementBannerProvider.parse("[{\"message\": \" Merry Christmas! \"}]", TODAY).get(0);
        assertEquals(message.getId(), "Merry Christmas!");
        assertEquals(message.getText(), "Merry Christmas!");
    }

    @Test
    public void blankOrMissingMessagesAndNonObjectsAreSkipped() throws IOException {
        final List<BannerMessage> messages = AnnouncementBannerProvider.parse(
                "[{\"id\": \"a\"}, {\"message\": \"  \"}, {\"message\": null}, \"text\", 3, {\"message\": \"ok\"}]", TODAY);
        assertEquals(messages.size(), 1);
        assertEquals(messages.get(0).getText(), "ok");
    }

    @Test
    public void multiLineMessageIsShownOnOneLine() throws IOException {
        final BannerMessage message = AnnouncementBannerProvider.parse("[{\"message\": \"line one\\n\\tline two\"}]", TODAY).get(0);
        assertEquals(message.getText(), "line one line two");
    }

    @Test
    public void expiredAnnouncementsAreSkipped() throws IOException {
        final List<BannerMessage> messages = AnnouncementBannerProvider.parse("""
                [
                  {"id": "past", "message": "past", "expires": "2026-12-01"},
                  {"id": "today", "message": "today", "expires": "2026-12-02"},
                  {"id": "future", "message": "future", "expires": "2026-12-25"},
                  {"id": "invalid", "message": "invalid date is ignored", "expires": "next week"}
                ]
                """, TODAY);
        assertEquals(messages.stream().map(BannerMessage::getId).toList(), List.of("today", "future", "invalid"));
    }

    @Test
    public void onlyHttpLinksAreKept() {
        assertEquals(AnnouncementBannerProvider.parseLink("https://example.com/a"), URI.create("https://example.com/a"));
        assertEquals(AnnouncementBannerProvider.parseLink("http://example.com/a"), URI.create("http://example.com/a"));
        assertNull(AnnouncementBannerProvider.parseLink("file:///C:/Windows/system32/calc.exe"));
        assertNull(AnnouncementBannerProvider.parseLink("javascript:alert(1)"));
        assertNull(AnnouncementBannerProvider.parseLink("not a link"));
        assertNull(AnnouncementBannerProvider.parseLink(null));
    }

    @Test
    public void colorsParse() {
        assertEquals(AnnouncementBannerProvider.parseColor("#FF0000", Color.BLUE), new Color(255, 0, 0));
        assertEquals(AnnouncementBannerProvider.parseColor("0x00FF00", Color.BLUE), new Color(0, 255, 0));
        assertEquals(AnnouncementBannerProvider.parseColor("Red", Color.BLUE).getRed(), 255);
        assertEquals(AnnouncementBannerProvider.parseColor(null, Color.BLUE), Color.BLUE);
        assertEquals(AnnouncementBannerProvider.parseColor("", Color.BLUE), Color.BLUE);
        assertEquals(AnnouncementBannerProvider.parseColor("notacolor", Color.BLUE), Color.BLUE);
        assertEquals(AnnouncementBannerProvider.parseColor("1,2", Color.BLUE), Color.BLUE);
    }

    @Test
    public void invalidJsonThrowsWhenParsed() {
        assertThrows(IOException.class, () -> AnnouncementBannerProvider.parse("{not json", TODAY));
    }

    // ---- failures never break the application ----

    @Test
    public void invalidJsonShowsNothing() {
        prefs.putBoolean(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED, true);
        content = "{not json";
        assertTrue(provider().load().isEmpty());
    }

    @Test
    public void unreachableUrlShowsNothing() {
        prefs.putBoolean(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED, true);
        final AnnouncementBannerProvider provider = new AnnouncementBannerProvider(prefs, url -> {
            throw new IOException("offline");
        }, Runnable::run, () -> TODAY);
        assertTrue(provider.load().isEmpty());
    }

    @Test
    public void readsLocalFileUrl() throws IOException {
        final Path file = Files.createTempFile("announcements", ".json");
        try {
            Files.writeString(file, THREE, StandardCharsets.UTF_8);
            assertEquals(AnnouncementBannerProvider.read(file.toUri().toString()), THREE);
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test
    public void readRejectsOversizedFiles() throws IOException {
        final Path file = Files.createTempFile("announcements", ".json");
        try {
            Files.write(file, new byte[AnnouncementBannerProvider.MAX_FILE_BYTES + 1]);
            assertThrows(IOException.class, () -> AnnouncementBannerProvider.read(file.toUri().toString()));
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test
    public void readRejectsInvalidUrls() {
        assertThrows(IOException.class, () -> AnnouncementBannerProvider.read("not a url"));
    }

    // ---- notifications ----

    @Test
    public void getMessagesLoadsOnceAndNotifiesListeners() {
        prefs.putBoolean(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED, true);
        content = THREE;
        final AnnouncementBannerProvider provider = provider();
        final AtomicInteger changes = new AtomicInteger();
        provider.addChangeListener(e -> changes.incrementAndGet());

        assertEquals(provider.getMessages().size(), 3);
        assertEquals(provider.getMessages().size(), 3);
        assertEquals(fetchedUrls.size(), 1, "the file should only be fetched once");
        assertEquals(changes.get(), 1);
    }

    @Test
    public void turningOffInSettingsClearsMessages() throws InterruptedException {
        prefs.putBoolean(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED, true);
        final AnnouncementBannerProvider provider = provider();
        assertEquals(provider.getMessages().size(), 1);

        // preference change events are delivered on another thread
        final CountDownLatch changed = new CountDownLatch(1);
        provider.addChangeListener(e -> changed.countDown());
        prefs.putBoolean(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED, false);

        assertTrue(changed.await(10, TimeUnit.SECONDS), "turning announcements off should refresh the provider");
        assertTrue(provider.getMessages().isEmpty());
    }

    @Test
    public void changingUrlInSettingsFetchesNewUrl() throws InterruptedException {
        prefs.putBoolean(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED, true);
        final AnnouncementBannerProvider provider = provider();
        provider.getMessages();

        final CountDownLatch changed = new CountDownLatch(1);
        provider.addChangeListener(e -> changed.countDown());
        content = THREE;
        prefs.put(ApplicationPreferenceKeys.ANNOUNCEMENTS_URL, USER_URL);

        assertTrue(changed.await(10, TimeUnit.SECONDS), "changing the URL should refresh the provider");
        assertEquals(fetchedUrls.get(fetchedUrls.size() - 1), USER_URL);
        assertEquals(provider.getMessages().size(), 3);
    }
}
