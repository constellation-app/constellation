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
package au.gov.asd.tac.constellation.preferences;

import java.util.UUID;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * Tests for how the announcement settings combine the .conf file (system properties) with the user's settings.
 *
 * @author daceiankelly
 */
public class ApplicationPreferenceKeysAnnouncementsNGTest {

    private static final String CONF_DEFAULT_URL = "https://intranet.example/announcements.json";
    private static final String ADMIN_URL = "\\\\server\\share\\admin-announcements.json";
    private static final String USER_URL = "file:///C:/announcements.json";

    private Preferences prefs;

    private static void clearProperties() {
        System.clearProperty(ApplicationPreferenceKeys.DEFAULT_ANNOUNCEMENTS_URL_PROPERTY);
        System.clearProperty(ApplicationPreferenceKeys.ADMIN_ANNOUNCEMENTS_URL_PROPERTY);
        System.clearProperty(ApplicationPreferenceKeys.COMBINED_ANNOUNCEMENTS_PROPERTY);
        System.clearProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_DEV_TEST_VERSION_PROPERTY);
    }

    @BeforeMethod
    public void setUpMethod() {
        clearProperties();
        prefs = Preferences.userRoot().node("constellation-test-announcements-" + UUID.randomUUID());
    }

    @AfterMethod
    public void tearDownMethod() throws BackingStoreException {
        clearProperties();
        prefs.removeNode();
    }

    // ---- general announcements on/off ----

    @Test
    public void generalOnByDefault() {
        assertTrue(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED_DEFAULT);
        assertTrue(ApplicationPreferenceKeys.isAnnouncementsEnabled(prefs));
    }

    @Test
    public void userCanTurnGeneralOff() {
        prefs.putBoolean(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED, false);
        assertFalse(ApplicationPreferenceKeys.isAnnouncementsEnabled(prefs));
    }

    @Test
    public void userCanTurnGeneralBackOn() {
        prefs.putBoolean(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED, false);
        prefs.putBoolean(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED, true);
        assertTrue(ApplicationPreferenceKeys.isAnnouncementsEnabled(prefs));
    }

    // ---- general announcements URL ----

    @Test
    public void defaultUrlIsGithub() {
        assertEquals(ApplicationPreferenceKeys.getDefaultAnnouncementsUrl(),
                "https://raw.githubusercontent.com/constellation-app/constellation/master/announcements.json");
        assertEquals(ApplicationPreferenceKeys.getAnnouncementsUrl(prefs), ApplicationPreferenceKeys.ANNOUNCEMENTS_URL_DEFAULT);
    }

    @Test
    public void confChangesTheDefaultUrl() {
        System.setProperty(ApplicationPreferenceKeys.DEFAULT_ANNOUNCEMENTS_URL_PROPERTY, " " + CONF_DEFAULT_URL + " ");
        assertEquals(ApplicationPreferenceKeys.getDefaultAnnouncementsUrl(), CONF_DEFAULT_URL);
        assertEquals(ApplicationPreferenceKeys.getAnnouncementsUrl(prefs), CONF_DEFAULT_URL);
    }

    @Test
    public void blankConfDefaultUrlUsesGithub() {
        System.setProperty(ApplicationPreferenceKeys.DEFAULT_ANNOUNCEMENTS_URL_PROPERTY, "  ");
        assertEquals(ApplicationPreferenceKeys.getAnnouncementsUrl(prefs), ApplicationPreferenceKeys.ANNOUNCEMENTS_URL_DEFAULT);
    }

    @Test
    public void userUrlOverridesDefault() {
        System.setProperty(ApplicationPreferenceKeys.DEFAULT_ANNOUNCEMENTS_URL_PROPERTY, CONF_DEFAULT_URL);
        prefs.put(ApplicationPreferenceKeys.ANNOUNCEMENTS_URL, USER_URL);
        assertEquals(ApplicationPreferenceKeys.getAnnouncementsUrl(prefs), USER_URL);
    }

    @Test
    public void blankUserUrlUsesDefault() {
        prefs.put(ApplicationPreferenceKeys.ANNOUNCEMENTS_URL, "   ");
        assertEquals(ApplicationPreferenceKeys.getAnnouncementsUrl(prefs), ApplicationPreferenceKeys.ANNOUNCEMENTS_URL_DEFAULT);
    }

    // ---- admin announcements ----

    @Test
    public void noAdminAnnouncementsByDefault() {
        assertNull(ApplicationPreferenceKeys.getAdminAnnouncementsUrl());
    }

    @Test
    public void adminUrlFromConf() {
        System.setProperty(ApplicationPreferenceKeys.ADMIN_ANNOUNCEMENTS_URL_PROPERTY, " " + ADMIN_URL + " ");
        assertEquals(ApplicationPreferenceKeys.getAdminAnnouncementsUrl(), ADMIN_URL);
    }

    @Test
    public void blankAdminUrlMeansNoAdminAnnouncements() {
        System.setProperty(ApplicationPreferenceKeys.ADMIN_ANNOUNCEMENTS_URL_PROPERTY, "   ");
        assertNull(ApplicationPreferenceKeys.getAdminAnnouncementsUrl());
    }

    @Test
    public void adminUrlDoesNotChangeGeneralUrl() {
        System.setProperty(ApplicationPreferenceKeys.ADMIN_ANNOUNCEMENTS_URL_PROPERTY, ADMIN_URL);
        assertEquals(ApplicationPreferenceKeys.getAnnouncementsUrl(prefs), ApplicationPreferenceKeys.ANNOUNCEMENTS_URL_DEFAULT);
    }

    // ---- combining ----

    @Test
    public void combinedByDefault() {
        assertTrue(ApplicationPreferenceKeys.isCombinedAnnouncements());
    }

    @Test
    public void combinedTurnedOff() {
        System.setProperty(ApplicationPreferenceKeys.COMBINED_ANNOUNCEMENTS_PROPERTY, "false");
        assertFalse(ApplicationPreferenceKeys.isCombinedAnnouncements());
    }

    @Test
    public void combinedTurnedOffIgnoresCaseAndWhitespace() {
        System.setProperty(ApplicationPreferenceKeys.COMBINED_ANNOUNCEMENTS_PROPERTY, " FALSE ");
        assertFalse(ApplicationPreferenceKeys.isCombinedAnnouncements());
    }

    @Test
    public void combinedStaysOnForOtherValues() {
        System.setProperty(ApplicationPreferenceKeys.COMBINED_ANNOUNCEMENTS_PROPERTY, "true");
        assertTrue(ApplicationPreferenceKeys.isCombinedAnnouncements());
        System.setProperty(ApplicationPreferenceKeys.COMBINED_ANNOUNCEMENTS_PROPERTY, "no thanks");
        assertTrue(ApplicationPreferenceKeys.isCombinedAnnouncements());
    }

    // ---- dev test version ----

    @Test
    public void noDevTestVersionByDefault() {
        assertNull(ApplicationPreferenceKeys.getAnnouncementsDevTestVersion());
    }

    @Test
    public void devTestVersionFromConf() {
        System.setProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_DEV_TEST_VERSION_PROPERTY, " 3.6.1 ");
        assertEquals(ApplicationPreferenceKeys.getAnnouncementsDevTestVersion(), "3.6.1");
        assertEquals(ApplicationPreferenceKeys.ANNOUNCEMENTS_DEV_TEST_VERSION_PROPERTY, "constellation.announcements.devTestVersion");
    }

    @Test
    public void blankDevTestVersionIsIgnored() {
        System.setProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_DEV_TEST_VERSION_PROPERTY, "  ");
        assertNull(ApplicationPreferenceKeys.getAnnouncementsDevTestVersion());
    }
}
