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
import com.fasterxml.jackson.databind.ObjectMapper;
import java.awt.Color;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 5);
    private static final String VERSION = "v3.6.1";
    private static final String GENERAL_URL = ApplicationPreferenceKeys.ANNOUNCEMENTS_URL_DEFAULT;
    private static final String CONF_DEFAULT_URL = "https://intranet.example/announcements.json";
    private static final String USER_URL = "https://user.example/announcements.json";
    private static final String ADMIN_URL = "C:\\admin\\announcements.json";

    private static final String GENERAL_ONE = """
            {"announcements": [
              {"id": "release", "message": "Constellation version 1000 is now available!"}
            ]}
            """;

    private static final String GENERAL_THREE = """
            {"announcements": [
              {"id": "release", "message": "Constellation version 1000 is now available!", "background": "#0B6E3A", "foreground": "#FFFFFF", "priority": 3},
              {"id": "issue", "message": "Issue identified with a function, see details", "priority": 1, "link": "https://github.com/constellation-app/constellation/issues/1", "linkText": "details"},
              {"id": "xmas", "message": "Merry Christmas!", "background": "Red", "foreground": "White"}
            ]}
            """;

    private static final String ADMIN_TWO = """
            {"announcements": [
              {"id": "admin-maintenance", "message": "Local system maintenance tonight", "priority": 1},
              {"id": "admin-training", "message": "Constellation training on Friday", "priority": 4}
            ]}
            """;

    private Preferences prefs;
    private Map<String, String> files;
    private List<String> fetchedUrls;
    private String version;

    private static void clearProperties() {
        System.clearProperty(ApplicationPreferenceKeys.DEFAULT_ANNOUNCEMENTS_URL_PROPERTY);
        System.clearProperty(ApplicationPreferenceKeys.ADMIN_ANNOUNCEMENTS_URL_PROPERTY);
        System.clearProperty(ApplicationPreferenceKeys.COMBINED_ANNOUNCEMENTS_PROPERTY);
        System.clearProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_DEV_TEST_VERSION_PROPERTY);
    }

    @BeforeMethod
    public void setUpMethod() {
        clearProperties();
        prefs = Preferences.userRoot().node("constellation-test-announcement-provider-" + UUID.randomUUID());
        files = new HashMap<>();
        files.put(GENERAL_URL, GENERAL_ONE);
        fetchedUrls = new ArrayList<>();
        version = VERSION;
    }

    @AfterMethod
    public void tearDownMethod() throws BackingStoreException {
        clearProperties();
        prefs.removeNode();
    }

    /**
     * A provider that runs on the calling thread and serves {@link #files} instead of reading URLs.
     */
    private AnnouncementBannerProvider provider() {
        return new AnnouncementBannerProvider(prefs, url -> {
            synchronized (fetchedUrls) {
                fetchedUrls.add(url);
            }
            final String content = files.get(url);
            if (content == null) {
                throw new IOException("not found: " + url);
            }
            return content;
        }, Runnable::run, () -> TODAY, () -> version);
    }

    private static List<String> ids(final List<BannerMessage> messages) {
        return messages.stream().map(BannerMessage::getId).toList();
    }

    private static List<BannerMessage> parse(final String json) throws IOException {
        return AnnouncementBannerProvider.parse(json, TODAY, VERSION);
    }

    // ---- general announcements on/off ----

    @Test
    public void generalOnByDefaultFromGithub() {
        assertEquals(ids(provider().load()), List.of("release"));
        assertEquals(fetchedUrls, List.of(GENERAL_URL));
    }

    @Test
    public void generalTurnedOffShowsNothingAndNeverFetches() {
        prefs.putBoolean(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED, false);
        assertTrue(provider().load().isEmpty());
        assertTrue(fetchedUrls.isEmpty());
    }

    @Test
    public void generalFromConfDefaultUrl() {
        System.setProperty(ApplicationPreferenceKeys.DEFAULT_ANNOUNCEMENTS_URL_PROPERTY, CONF_DEFAULT_URL);
        files.put(CONF_DEFAULT_URL, GENERAL_THREE);
        assertEquals(provider().load().size(), 3);
        assertEquals(fetchedUrls, List.of(CONF_DEFAULT_URL));
    }

    @Test
    public void generalFromUserUrl() {
        System.setProperty(ApplicationPreferenceKeys.DEFAULT_ANNOUNCEMENTS_URL_PROPERTY, CONF_DEFAULT_URL);
        prefs.put(ApplicationPreferenceKeys.ANNOUNCEMENTS_URL, USER_URL);
        files.put(USER_URL, GENERAL_THREE);
        assertEquals(provider().load().size(), 3);
        assertEquals(fetchedUrls, List.of(USER_URL));
    }

    // ---- admin announcements ----

    @Test
    public void noAdminUrlUsesOnlyGeneral() {
        assertEquals(ids(provider().load()), List.of("release"));
    }

    @Test
    public void adminAndGeneralCombinedByDefaultAdminFirst() {
        System.setProperty(ApplicationPreferenceKeys.ADMIN_ANNOUNCEMENTS_URL_PROPERTY, ADMIN_URL);
        files.put(ADMIN_URL, ADMIN_TWO);
        assertEquals(ids(provider().load()), List.of("admin-maintenance", "admin-training", "release"));
    }

    @Test
    public void adminShownEvenWhenGeneralTurnedOff() {
        System.setProperty(ApplicationPreferenceKeys.ADMIN_ANNOUNCEMENTS_URL_PROPERTY, ADMIN_URL);
        files.put(ADMIN_URL, ADMIN_TWO);
        prefs.putBoolean(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED, false);
        assertEquals(ids(provider().load()), List.of("admin-maintenance", "admin-training"));
        assertEquals(fetchedUrls, List.of(ADMIN_URL), "general announcements should not be fetched");
    }

    @Test
    public void combiningOffShowsOnlyAdmin() {
        System.setProperty(ApplicationPreferenceKeys.ADMIN_ANNOUNCEMENTS_URL_PROPERTY, ADMIN_URL);
        System.setProperty(ApplicationPreferenceKeys.COMBINED_ANNOUNCEMENTS_PROPERTY, "false");
        files.put(ADMIN_URL, ADMIN_TWO);
        assertEquals(ids(provider().load()), List.of("admin-maintenance", "admin-training"));
        assertEquals(fetchedUrls, List.of(ADMIN_URL), "general announcements should not be fetched");
    }

    @Test
    public void combiningOffWithEmptyAdminFileUsesGeneral() {
        System.setProperty(ApplicationPreferenceKeys.ADMIN_ANNOUNCEMENTS_URL_PROPERTY, ADMIN_URL);
        System.setProperty(ApplicationPreferenceKeys.COMBINED_ANNOUNCEMENTS_PROPERTY, "false");
        files.put(ADMIN_URL, "{\"announcements\": []}");
        assertEquals(ids(provider().load()), List.of("release"));
    }

    @Test
    public void combiningOffWithUnreachableAdminFileUsesGeneral() {
        System.setProperty(ApplicationPreferenceKeys.ADMIN_ANNOUNCEMENTS_URL_PROPERTY, ADMIN_URL);
        System.setProperty(ApplicationPreferenceKeys.COMBINED_ANNOUNCEMENTS_PROPERTY, "false");
        assertEquals(ids(provider().load()), List.of("release"));
    }

    @Test
    public void combiningOffWithOnlyExpiredAdminAnnouncementsUsesGeneral() {
        System.setProperty(ApplicationPreferenceKeys.ADMIN_ANNOUNCEMENTS_URL_PROPERTY, ADMIN_URL);
        System.setProperty(ApplicationPreferenceKeys.COMBINED_ANNOUNCEMENTS_PROPERTY, "false");
        files.put(ADMIN_URL, "[{\"message\": \"old\", \"endDate\": \"2026-01-01\"}]");
        assertEquals(ids(provider().load()), List.of("release"));
    }

    @Test
    public void unreachableAdminFileStillShowsGeneral() {
        System.setProperty(ApplicationPreferenceKeys.ADMIN_ANNOUNCEMENTS_URL_PROPERTY, ADMIN_URL);
        assertEquals(ids(provider().load()), List.of("release"));
    }

    // ---- number of announcements ----

    @Test
    public void oneAnnouncementWithDefaults() {
        final List<BannerMessage> messages = provider().load();
        assertEquals(messages.size(), 1);
        final BannerMessage message = messages.get(0);
        assertEquals(message.getId(), "release");
        assertEquals(message.getText(), "Constellation version 1000 is now available!");
        assertEquals(message.getBackground(), BannerMessage.DEFAULT_BACKGROUND);
        assertEquals(message.getForeground(), BannerMessage.DEFAULT_FOREGROUND);
        assertEquals(message.getPriority(), BannerMessage.DEFAULT_PRIORITY);
        assertTrue(message.isDismissible());
        assertNull(message.getLink());
    }

    @Test
    public void threeAnnouncements() {
        files.put(GENERAL_URL, GENERAL_THREE);
        final List<BannerMessage> messages = provider().load();
        // file order is kept here; the banner sorts by priority
        assertEquals(ids(messages), List.of("release", "issue", "xmas"));

        assertEquals(messages.get(0).getBackground(), new Color(0x0B, 0x6E, 0x3A));
        assertEquals(messages.get(0).getForeground(), Color.WHITE);
        assertEquals(messages.get(0).getPriority(), 3);

        assertEquals(messages.get(1).getPriority(), 1);
        assertFalse(messages.get(1).isDismissible());
        assertEquals(messages.get(1).getLink(), URI.create("https://github.com/constellation-app/constellation/issues/1"));
        assertEquals(messages.get(1).getLinkText(), "details");

        assertEquals(messages.get(2).getBackground().getRed(), 255);
        assertEquals(messages.get(2).getForeground(), Color.WHITE);
    }

    @Test
    public void moreThanThreeAreAllReturnedForTheBanner() throws IOException {
        final StringBuilder json = new StringBuilder("[");
        for (int i = 1; i <= 5; i++) {
            json.append(i > 1 ? "," : "").append("{\"id\":\"a").append(i).append("\",\"message\":\"Message ").append(i).append("\"}");
        }
        json.append(']');
        assertEquals(parse(json.toString()).size(), 5);
    }

    @Test
    public void emptyFileShowsNothing() throws IOException {
        assertTrue(parse("{\"announcements\": []}").isEmpty());
        assertTrue(parse("{}").isEmpty());
        assertTrue(parse("").isEmpty());
    }

    // ---- priority ----

    @Test
    public void priorityValues() throws IOException {
        final List<BannerMessage> messages = parse("""
                [
                  {"id": "one", "message": "a", "priority": 1},
                  {"id": "two", "message": "b", "priority": "2"},
                  {"id": "missing", "message": "c"},
                  {"id": "zero", "message": "d", "priority": 0},
                  {"id": "text", "message": "e", "priority": "high"},
                  {"id": "decimal", "message": "f", "priority": 2.5}
                ]
                """);
        assertEquals(messages.stream().map(BannerMessage::getPriority).toList(),
                List.of(1, 2, BannerMessage.DEFAULT_PRIORITY, 1, BannerMessage.DEFAULT_PRIORITY, BannerMessage.DEFAULT_PRIORITY));
    }

    // ---- dates ----

    @Test
    public void dates() {
        assertTrue(AnnouncementBannerProvider.isWithinDates(null, null, TODAY), "no dates always shows");
        assertTrue(AnnouncementBannerProvider.isWithinDates("2026-12-05", null, TODAY), "start date is inclusive");
        assertTrue(AnnouncementBannerProvider.isWithinDates(null, "2026-12-05", TODAY), "end date is inclusive");
        assertTrue(AnnouncementBannerProvider.isWithinDates("2026-12-01", "2026-12-25", TODAY));
        assertFalse(AnnouncementBannerProvider.isWithinDates("2026-12-06", null, TODAY), "not started");
        assertFalse(AnnouncementBannerProvider.isWithinDates(null, "2026-12-04", TODAY), "ended");
        assertFalse(AnnouncementBannerProvider.isWithinDates("next week", null, TODAY), "invalid start date");
        assertFalse(AnnouncementBannerProvider.isWithinDates(null, "2026-13-01", TODAY), "invalid end date");
    }

    @Test
    public void datesInFile() throws IOException {
        final List<BannerMessage> messages = parse("""
                [
                  {"id": "always", "message": "a"},
                  {"id": "current", "message": "b", "startDate": "2026-12-01", "endDate": "2026-12-25"},
                  {"id": "future", "message": "c", "startDate": "2027-01-01"},
                  {"id": "past", "message": "d", "endDate": "2026-11-30"},
                  {"id": "invalid", "message": "e", "endDate": "soon"}
                ]
                """);
        assertEquals(ids(messages), List.of("always", "current"));
    }

    // ---- versions ----

    @Test
    public void versionsStartOnly() {
        assertTrue(AnnouncementBannerProvider.isWithinVersions("3.5", null, "v3.5.0"), "start is inclusive");
        assertTrue(AnnouncementBannerProvider.isWithinVersions("3.5", null, "v3.6.1"), "applies to later versions");
        assertTrue(AnnouncementBannerProvider.isWithinVersions("3.5", null, "v4.0.0"));
        assertFalse(AnnouncementBannerProvider.isWithinVersions("3.5", null, "v3.4.2"), "not for older versions");
    }

    @Test
    public void versionsEndOnly() {
        assertTrue(AnnouncementBannerProvider.isWithinVersions(null, "3.8", "v3.8.0"), "end is inclusive");
        assertTrue(AnnouncementBannerProvider.isWithinVersions(null, "3.8", "v3.8.2"), "end of 3.8 includes 3.8.2");
        assertTrue(AnnouncementBannerProvider.isWithinVersions(null, "3.8", "v2.1.0"), "applies to older versions");
        assertFalse(AnnouncementBannerProvider.isWithinVersions(null, "3.8", "v3.9.0"), "not for later versions");
    }

    @Test
    public void versionsStartAndEnd() {
        assertTrue(AnnouncementBannerProvider.isWithinVersions("3.5", "3.8", "v3.5.0-rc1"));
        assertTrue(AnnouncementBannerProvider.isWithinVersions("3.5", "3.8", "v3.6.1"));
        assertTrue(AnnouncementBannerProvider.isWithinVersions("3.5", "3.8", "3.8.9"));
        assertFalse(AnnouncementBannerProvider.isWithinVersions("3.5", "3.8", "v3.4.0"));
        assertFalse(AnnouncementBannerProvider.isWithinVersions("3.5", "3.8", "v3.9.0"));
    }

    @Test
    public void versionsNoneAppliesToAll() {
        assertTrue(AnnouncementBannerProvider.isWithinVersions(null, null, "v1.0.0"));
        assertTrue(AnnouncementBannerProvider.isWithinVersions(null, null, null));
    }

    @Test
    public void developmentBuildsSeeEverything() {
        assertTrue(AnnouncementBannerProvider.isWithinVersions("9.0", null, "(under development)"));
        assertTrue(AnnouncementBannerProvider.isWithinVersions(null, "1.0", "(under development)"));
        assertTrue(AnnouncementBannerProvider.isWithinVersions("9.0", null, null));
    }

    @Test
    public void invalidVersionIsNotShown() {
        assertFalse(AnnouncementBannerProvider.isWithinVersions("latest", null, "v3.6.1"));
        assertFalse(AnnouncementBannerProvider.isWithinVersions(null, "x.y", "v3.6.1"));
    }

    @Test
    public void parseVersions() {
        assertEquals(AnnouncementBannerProvider.parseVersion("3.5"), new int[]{3, 5});
        assertEquals(AnnouncementBannerProvider.parseVersion("v3.5.0-rc1"), new int[]{3, 5, 0});
        assertEquals(AnnouncementBannerProvider.parseVersion("V4"), new int[]{4});
        assertNull(AnnouncementBannerProvider.parseVersion("(under development)"));
        assertNull(AnnouncementBannerProvider.parseVersion("latest"));
    }

    @Test
    public void versionsInFile() throws IOException {
        final String json = """
                [
                  {"id": "all", "message": "a"},
                  {"id": "from-3.5", "message": "b", "startVersion": "3.5"},
                  {"id": "3.5-to-3.8", "message": "c", "startVersion": "3.5", "endVersion": "3.8"},
                  {"id": "up-to-3.4", "message": "d", "endVersion": "3.4"},
                  {"id": "from-4", "message": "e", "startVersion": "4.0"}
                ]
                """;
        assertEquals(ids(AnnouncementBannerProvider.parse(json, TODAY, "v3.6.1")), List.of("all", "from-3.5", "3.5-to-3.8"));
        assertEquals(ids(AnnouncementBannerProvider.parse(json, TODAY, "v3.3.0")), List.of("all", "up-to-3.4"));
        assertEquals(ids(AnnouncementBannerProvider.parse(json, TODAY, "v4.1.0")), List.of("all", "from-3.5", "from-4"));
        assertEquals(ids(AnnouncementBannerProvider.parse(json, TODAY, "(under development)")).size(), 5);
    }

    @Test
    public void providerUsesRunningVersion() {
        files.put(GENERAL_URL, "[{\"id\": \"old\", \"message\": \"old\", \"endVersion\": \"3.0\"}, {\"id\": \"new\", \"message\": \"new\", \"startVersion\": \"3.5\"}]");
        version = "v3.6.1";
        assertEquals(ids(provider().load()), List.of("new"));
        version = "v2.9.0";
        assertEquals(ids(provider().load()), List.of("old"));
    }

    // ---- dev test version ----

    private static final String DEV_BUILD = "(under development)";
    private static final String VERSIONED_FILE = "[{\"id\": \"old\", \"message\": \"old\", \"endVersion\": \"3.0\"},"
            + " {\"id\": \"new\", \"message\": \"new\", \"startVersion\": \"3.5\"},"
            + " {\"id\": \"all\", \"message\": \"all\"}]";

    @Test
    public void devBuildWithoutTestVersionShowsEverything() {
        files.put(GENERAL_URL, VERSIONED_FILE);
        version = DEV_BUILD;
        assertEquals(ids(provider().load()), List.of("old", "new", "all"));
    }

    @Test
    public void devBuildUsesTestVersion() {
        files.put(GENERAL_URL, VERSIONED_FILE);
        version = DEV_BUILD;
        System.setProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_DEV_TEST_VERSION_PROPERTY, "3.6.1");
        assertEquals(ids(provider().load()), List.of("new", "all"));
        System.setProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_DEV_TEST_VERSION_PROPERTY, " v2.9.0 ");
        assertEquals(ids(provider().load()), List.of("old", "all"));
    }

    @Test
    public void devTestVersionAppliesToAdminAnnouncementsToo() {
        files.put(ADMIN_URL, VERSIONED_FILE);
        System.setProperty(ApplicationPreferenceKeys.ADMIN_ANNOUNCEMENTS_URL_PROPERTY, ADMIN_URL);
        System.setProperty(ApplicationPreferenceKeys.COMBINED_ANNOUNCEMENTS_PROPERTY, "false");
        version = DEV_BUILD;
        System.setProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_DEV_TEST_VERSION_PROPERTY, "3.6.1");
        assertEquals(ids(provider().load()), List.of("new", "all"));
    }

    @Test
    public void releaseBuildIgnoresTestVersion() {
        files.put(GENERAL_URL, VERSIONED_FILE);
        version = "v3.6.1";
        System.setProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_DEV_TEST_VERSION_PROPERTY, "2.9.0");
        assertEquals(ids(provider().load()), List.of("new", "all"));
    }

    @Test
    public void invalidTestVersionShowsEverything() {
        files.put(GENERAL_URL, VERSIONED_FILE);
        version = DEV_BUILD;
        System.setProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_DEV_TEST_VERSION_PROPERTY, "latest");
        assertEquals(ids(provider().load()), List.of("old", "new", "all"));
    }

    @Test
    public void effectiveVersion() {
        assertEquals(AnnouncementBannerProvider.getEffectiveVersion("v3.6.1", null), "v3.6.1");
        assertEquals(AnnouncementBannerProvider.getEffectiveVersion("v3.6.1", "2.0"), "v3.6.1", "release builds keep their version");
        assertEquals(AnnouncementBannerProvider.getEffectiveVersion(DEV_BUILD, null), DEV_BUILD);
        assertEquals(AnnouncementBannerProvider.getEffectiveVersion(DEV_BUILD, "  "), DEV_BUILD);
        assertEquals(AnnouncementBannerProvider.getEffectiveVersion(DEV_BUILD, " 3.7.0 "), "3.7.0");
        assertEquals(AnnouncementBannerProvider.getEffectiveVersion(null, "3.7.0"), "3.7.0", "unknown version counts as a dev build");
        assertEquals(AnnouncementBannerProvider.getEffectiveVersion(DEV_BUILD, "latest"), DEV_BUILD);
    }

    // ---- links ----

    @Test
    public void linkTextInsideMessage() throws IOException {
        final BannerMessage message = parse("[{\"message\": \"Issue found, see details here\", \"link\": \"https://example.com\", \"linkText\": \"details\"}]").get(0);
        assertEquals(message.getText(), "Issue found, see details here");
        assertEquals(message.getTextBeforeLink(), "Issue found, see ");
        assertEquals(message.getLinkText(), "details");
        assertEquals(message.getTextAfterLink(), " here");
    }

    @Test
    public void linkWithoutLinkTextAddsClickHere() throws IOException {
        final BannerMessage message = parse("[{\"message\": \"Issue found\", \"link\": \"https://example.com\"}]").get(0);
        assertEquals(message.getText(), "Issue found (click here)");
        assertEquals(message.getTextBeforeLink(), "Issue found ");
        assertEquals(message.getLinkText(), BannerMessage.DEFAULT_LINK_TEXT);
        assertEquals(message.getTextAfterLink(), "");
    }

    @Test
    public void linkTextNotInMessageIsAddedAtEnd() throws IOException {
        final BannerMessage message = parse("[{\"message\": \"Issue found\", \"link\": \"https://example.com\", \"linkText\": \"[more]\"}]").get(0);
        assertEquals(message.getText(), "Issue found [more]");
        assertEquals(message.getLinkText(), "[more]");
    }

    @Test
    public void linkTextWithoutLinkIsIgnored() throws IOException {
        final BannerMessage message = parse("[{\"message\": \"No link here\", \"linkText\": \"here\"}]").get(0);
        assertEquals(message.getText(), "No link here");
        assertNull(message.getLinkText());
        assertNull(message.getLink());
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

    // ---- other file content ----

    @Test
    public void topLevelArrayIsAccepted() throws IOException {
        assertEquals(parse("[{\"message\": \"Merry Christmas!\"}]").size(), 1);
    }

    @Test
    public void missingIdDefaultsToMessage() throws IOException {
        final BannerMessage message = parse("[{\"message\": \" Merry Christmas! \"}]").get(0);
        assertEquals(message.getId(), "Merry Christmas!");
    }

    @Test
    public void blankOrMissingMessagesAndNonObjectsAreSkipped() throws IOException {
        final List<BannerMessage> messages = parse("[{\"id\": \"a\"}, {\"message\": \"  \"}, {\"message\": null}, \"text\", 3, {\"message\": \"ok\"}]");
        assertEquals(messages.size(), 1);
        assertEquals(messages.get(0).getText(), "ok");
    }

    @Test
    public void multiLineMessageIsShownOnOneLine() throws IOException {
        assertEquals(parse("[{\"message\": \"line one\\n\\tline two\"}]").get(0).getText(), "line one line two");
    }

    @Test
    public void colorsParse() {
        assertEquals(AnnouncementBannerProvider.parseColor("#FF0000", Color.BLUE), new Color(255, 0, 0));
        assertEquals(AnnouncementBannerProvider.parseColor("0x00FF00", Color.BLUE), new Color(0, 255, 0));
        assertEquals(AnnouncementBannerProvider.parseColor("Red", Color.BLUE).getRed(), 255);
        assertEquals(AnnouncementBannerProvider.parseColor(null, Color.BLUE), Color.BLUE);
        assertEquals(AnnouncementBannerProvider.parseColor("notacolor", Color.BLUE), Color.BLUE);
        assertEquals(AnnouncementBannerProvider.parseColor("1,2", Color.BLUE), Color.BLUE);
    }

    @Test
    public void priorityParseHandlesNull() {
        assertEquals(AnnouncementBannerProvider.parsePriority(null), BannerMessage.DEFAULT_PRIORITY);
        assertEquals(AnnouncementBannerProvider.parsePriority(new ObjectMapper().nullNode()), BannerMessage.DEFAULT_PRIORITY);
    }

    // ---- failures never break the application ----

    @Test
    public void invalidJsonThrowsWhenParsed() {
        assertThrows(IOException.class, () -> parse("{not json"));
    }

    @Test
    public void invalidJsonShowsNothing() {
        files.put(GENERAL_URL, "{not json");
        assertTrue(provider().load().isEmpty());
    }

    @Test
    public void unreachableUrlShowsNothing() {
        files.clear();
        assertTrue(provider().load().isEmpty());
    }

    // ---- reading files ----

    @Test
    public void toUriAcceptsUrlsAndPaths() throws IOException {
        assertEquals(AnnouncementBannerProvider.toUri("https://example.com/a.json"), URI.create("https://example.com/a.json"));
        assertEquals(AnnouncementBannerProvider.toUri("file:///C:/a.json").getScheme(), "file");
        assertEquals(AnnouncementBannerProvider.toUri("C:\\admin\\a.json").getScheme(), "file");
        assertEquals(AnnouncementBannerProvider.toUri("C:/admin/a.json").getScheme(), "file");
        assertEquals(AnnouncementBannerProvider.toUri("\\\\server\\share\\a.json").getScheme(), "file");
        assertEquals(AnnouncementBannerProvider.toUri("announcements.json").getScheme(), "file");
    }

    @Test
    public void readsFileUrlAndPlainPath() throws IOException {
        final Path file = Files.createTempFile("announcements", ".json");
        try {
            Files.writeString(file, GENERAL_THREE, StandardCharsets.UTF_8);
            assertEquals(AnnouncementBannerProvider.read(file.toUri().toString()), GENERAL_THREE);
            assertEquals(AnnouncementBannerProvider.read(file.toAbsolutePath().toString()), GENERAL_THREE);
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
    public void readMissingFileFails() {
        assertThrows(IOException.class, () -> AnnouncementBannerProvider.read("C:\\does\\not\\exist\\" + UUID.randomUUID() + ".json"));
    }

    // ---- notifications ----

    @Test
    public void getMessagesLoadsOnceAndNotifiesListeners() {
        files.put(GENERAL_URL, GENERAL_THREE);
        final AnnouncementBannerProvider provider = provider();
        final AtomicInteger changes = new AtomicInteger();
        provider.addChangeListener(e -> changes.incrementAndGet());

        assertEquals(provider.getMessages().size(), 3);
        assertEquals(provider.getMessages().size(), 3);
        assertEquals(fetchedUrls.size(), 1, "the file should only be fetched once");
        assertEquals(changes.get(), 1);
    }

    @Test
    public void turningOffInSettingsClearsGeneralMessages() throws InterruptedException {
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
    public void turningOffInSettingsKeepsAdminMessages() throws InterruptedException {
        System.setProperty(ApplicationPreferenceKeys.ADMIN_ANNOUNCEMENTS_URL_PROPERTY, ADMIN_URL);
        files.put(ADMIN_URL, ADMIN_TWO);
        final AnnouncementBannerProvider provider = provider();
        assertEquals(provider.getMessages().size(), 3);

        final CountDownLatch changed = new CountDownLatch(1);
        provider.addChangeListener(e -> changed.countDown());
        prefs.putBoolean(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED, false);

        assertTrue(changed.await(10, TimeUnit.SECONDS));
        assertEquals(ids(provider.getMessages()), List.of("admin-maintenance", "admin-training"));
    }

    @Test
    public void changingUrlInSettingsFetchesNewUrl() throws InterruptedException {
        final AnnouncementBannerProvider provider = provider();
        provider.getMessages();

        final CountDownLatch changed = new CountDownLatch(1);
        provider.addChangeListener(e -> changed.countDown());
        files.put(USER_URL, GENERAL_THREE);
        prefs.put(ApplicationPreferenceKeys.ANNOUNCEMENTS_URL, USER_URL);

        assertTrue(changed.await(10, TimeUnit.SECONDS), "changing the URL should refresh the provider");
        synchronized (fetchedUrls) {
            assertEquals(fetchedUrls.get(fetchedUrls.size() - 1), USER_URL);
        }
        assertEquals(provider.getMessages().size(), 3);
    }
}
