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
import static org.testng.Assert.assertTrue;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * Tests for how the announcement settings combine the build/administrator configuration (system properties) with
 * the user's settings.
 *
 * @author daceiankelly
 */
public class ApplicationPreferenceKeysAnnouncementsNGTest {

    private static final String CONFIG_URL = "https://intranet.example/announcements.json";
    private static final String USER_URL = "file:///C:/announcements.json";

    private Preferences prefs;

    @BeforeMethod
    public void setUpMethod() {
        System.clearProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED_PROPERTY);
        System.clearProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_URL_PROPERTY);
        prefs = Preferences.userRoot().node("constellation-test-announcements-" + UUID.randomUUID());
    }

    @AfterMethod
    public void tearDownMethod() throws BackingStoreException {
        System.clearProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED_PROPERTY);
        System.clearProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_URL_PROPERTY);
        prefs.removeNode();
    }

    @Test
    public void offByDefault() {
        assertFalse(ApplicationPreferenceKeys.isAnnouncementsEnforced());
        assertFalse(ApplicationPreferenceKeys.isAnnouncementsEnabled(prefs));
    }

    @Test
    public void userSettingOn() {
        prefs.putBoolean(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED, true);
        assertFalse(ApplicationPreferenceKeys.isAnnouncementsEnforced());
        assertTrue(ApplicationPreferenceKeys.isAnnouncementsEnabled(prefs));
    }

    @Test
    public void userSettingOff() {
        prefs.putBoolean(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED, false);
        assertFalse(ApplicationPreferenceKeys.isAnnouncementsEnabled(prefs));
    }

    @Test
    public void configOnCannotBeTurnedOffByUser() {
        System.setProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED_PROPERTY, "true");
        prefs.putBoolean(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED, false);
        assertTrue(ApplicationPreferenceKeys.isAnnouncementsEnforced());
        assertTrue(ApplicationPreferenceKeys.isAnnouncementsEnabled(prefs));
    }

    @Test
    public void configOnIsCaseAndWhitespaceTolerant() {
        System.setProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED_PROPERTY, " TRUE ");
        assertTrue(ApplicationPreferenceKeys.isAnnouncementsEnforced());
    }

    @Test
    public void configOffLeavesItToTheUser() {
        System.setProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED_PROPERTY, "false");
        assertFalse(ApplicationPreferenceKeys.isAnnouncementsEnforced());
        assertFalse(ApplicationPreferenceKeys.isAnnouncementsEnabled(prefs));
        prefs.putBoolean(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED, true);
        assertTrue(ApplicationPreferenceKeys.isAnnouncementsEnabled(prefs));
    }

    @Test
    public void configInvalidValueIsNotEnforced() {
        System.setProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED_PROPERTY, "yes please");
        assertFalse(ApplicationPreferenceKeys.isAnnouncementsEnforced());
    }

    @Test
    public void defaultUrlIsGithub() {
        assertEquals(ApplicationPreferenceKeys.getDefaultAnnouncementsUrl(), ApplicationPreferenceKeys.ANNOUNCEMENTS_URL_DEFAULT);
        assertEquals(ApplicationPreferenceKeys.getAnnouncementsUrl(prefs),
                "https://raw.githubusercontent.com/constellation-app/constellation/master/announcements.json");
    }

    @Test
    public void configUrlChangesTheDefault() {
        System.setProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_URL_PROPERTY, " " + CONFIG_URL + " ");
        assertEquals(ApplicationPreferenceKeys.getDefaultAnnouncementsUrl(), CONFIG_URL);
        assertEquals(ApplicationPreferenceKeys.getAnnouncementsUrl(prefs), CONFIG_URL);
    }

    @Test
    public void blankConfigUrlUsesGithub() {
        System.setProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_URL_PROPERTY, "  ");
        assertEquals(ApplicationPreferenceKeys.getAnnouncementsUrl(prefs), ApplicationPreferenceKeys.ANNOUNCEMENTS_URL_DEFAULT);
    }

    @Test
    public void userUrlOverridesDefaultWhenNotEnforced() {
        System.setProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_URL_PROPERTY, CONFIG_URL);
        prefs.put(ApplicationPreferenceKeys.ANNOUNCEMENTS_URL, USER_URL);
        assertEquals(ApplicationPreferenceKeys.getAnnouncementsUrl(prefs), USER_URL);
    }

    @Test
    public void blankUserUrlUsesDefault() {
        prefs.put(ApplicationPreferenceKeys.ANNOUNCEMENTS_URL, "   ");
        assertEquals(ApplicationPreferenceKeys.getAnnouncementsUrl(prefs), ApplicationPreferenceKeys.ANNOUNCEMENTS_URL_DEFAULT);
    }

    @Test
    public void userUrlIgnoredWhenEnforced() {
        System.setProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED_PROPERTY, "true");
        System.setProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_URL_PROPERTY, CONFIG_URL);
        prefs.put(ApplicationPreferenceKeys.ANNOUNCEMENTS_URL, USER_URL);
        assertEquals(ApplicationPreferenceKeys.getAnnouncementsUrl(prefs), CONFIG_URL);
    }

    @Test
    public void userUrlIgnoredWhenEnforcedWithoutConfigUrl() {
        System.setProperty(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED_PROPERTY, "true");
        prefs.put(ApplicationPreferenceKeys.ANNOUNCEMENTS_URL, USER_URL);
        assertEquals(ApplicationPreferenceKeys.getAnnouncementsUrl(prefs), ApplicationPreferenceKeys.ANNOUNCEMENTS_URL_DEFAULT);
    }
}
