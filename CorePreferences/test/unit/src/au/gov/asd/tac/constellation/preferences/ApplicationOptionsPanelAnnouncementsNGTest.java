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
 * Tests for the announcement settings in the Application options panel and its controller.
 *
 * @author daceiankelly
 */
public class ApplicationOptionsPanelAnnouncementsNGTest {

    private static final String OTHER_URL = "https://intranet.example/announcements.json";

    private Preferences prefs;

    @BeforeMethod
    public void setUpMethod() {
        System.clearProperty(ApplicationPreferenceKeys.DEFAULT_ANNOUNCEMENTS_URL_PROPERTY);
        System.clearProperty(ApplicationPreferenceKeys.ADMIN_ANNOUNCEMENTS_URL_PROPERTY);
        prefs = Preferences.userRoot().node("constellation-test-announcements-panel-" + UUID.randomUUID());
    }

    @AfterMethod
    public void tearDownMethod() throws BackingStoreException {
        System.clearProperty(ApplicationPreferenceKeys.DEFAULT_ANNOUNCEMENTS_URL_PROPERTY);
        System.clearProperty(ApplicationPreferenceKeys.ADMIN_ANNOUNCEMENTS_URL_PROPERTY);
        prefs.removeNode();
    }

    @Test
    public void panelGeneralAnnouncementsTickedByDefault() {
        assertTrue(new ApplicationOptionsPanel().isAnnouncementsEnabled());
    }

    @Test
    public void panelSetGetAnnouncementsEnabled() {
        final ApplicationOptionsPanel panel = new ApplicationOptionsPanel();
        panel.setAnnouncementsEnabled(false);
        assertFalse(panel.isAnnouncementsEnabled());
        panel.setAnnouncementsEnabled(true);
        assertTrue(panel.isAnnouncementsEnabled());
    }

    @Test
    public void panelSetGetAnnouncementsUrlIsTrimmed() {
        final ApplicationOptionsPanel panel = new ApplicationOptionsPanel();
        panel.setAnnouncementsUrl("  " + OTHER_URL + "  ");
        assertEquals(panel.getAnnouncementsUrl(), OTHER_URL);
    }

    @Test
    public void panelAdminNoteHiddenByDefault() {
        assertFalse(new ApplicationOptionsPanel().isAdminAnnouncementsConfigured());
    }

    @Test
    public void panelSetGetAdminAnnouncementsConfigured() {
        final ApplicationOptionsPanel panel = new ApplicationOptionsPanel();
        panel.setAdminAnnouncementsConfigured(true);
        assertTrue(panel.isAdminAnnouncementsConfigured());
        panel.setAdminAnnouncementsConfigured(false);
        assertFalse(panel.isAdminAnnouncementsConfigured());
    }

    @Test
    public void notChangedWhenPanelMatchesDefaults() {
        final ApplicationOptionsPanel panel = new ApplicationOptionsPanel();
        panel.setAnnouncementsEnabled(true);
        panel.setAnnouncementsUrl(ApplicationPreferenceKeys.ANNOUNCEMENTS_URL_DEFAULT);
        assertFalse(ApplicationOptionsPanelController.isAnnouncementsChanged(panel, prefs));
    }

    @Test
    public void blankPanelUrlMeansDefault() {
        final ApplicationOptionsPanel panel = new ApplicationOptionsPanel();
        panel.setAnnouncementsEnabled(true);
        panel.setAnnouncementsUrl("");
        assertFalse(ApplicationOptionsPanelController.isAnnouncementsChanged(panel, prefs));
    }

    @Test
    public void changedWhenUserTurnsOff() {
        final ApplicationOptionsPanel panel = new ApplicationOptionsPanel();
        panel.setAnnouncementsEnabled(false);
        panel.setAnnouncementsUrl(ApplicationPreferenceKeys.ANNOUNCEMENTS_URL_DEFAULT);
        assertTrue(ApplicationOptionsPanelController.isAnnouncementsChanged(panel, prefs));
    }

    @Test
    public void changedWhenUserTurnsBackOn() {
        prefs.putBoolean(ApplicationPreferenceKeys.ANNOUNCEMENTS_ENABLED, false);
        final ApplicationOptionsPanel panel = new ApplicationOptionsPanel();
        panel.setAnnouncementsEnabled(true);
        panel.setAnnouncementsUrl(ApplicationPreferenceKeys.ANNOUNCEMENTS_URL_DEFAULT);
        assertTrue(ApplicationOptionsPanelController.isAnnouncementsChanged(panel, prefs));
    }

    @Test
    public void changedWhenUserChangesUrl() {
        final ApplicationOptionsPanel panel = new ApplicationOptionsPanel();
        panel.setAnnouncementsEnabled(true);
        panel.setAnnouncementsUrl(OTHER_URL);
        assertTrue(ApplicationOptionsPanelController.isAnnouncementsChanged(panel, prefs));
    }

    @Test
    public void confDefaultUrlIsNotAChange() {
        System.setProperty(ApplicationPreferenceKeys.DEFAULT_ANNOUNCEMENTS_URL_PROPERTY, OTHER_URL);
        final ApplicationOptionsPanel panel = new ApplicationOptionsPanel();
        panel.setAnnouncementsEnabled(true);
        panel.setAnnouncementsUrl(OTHER_URL);
        assertFalse(ApplicationOptionsPanelController.isAnnouncementsChanged(panel, prefs));
    }
}
