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

import au.gov.asd.tac.constellation.preferences.rest.RestDirectory;
import java.io.File;
import java.util.prefs.Preferences;
import org.openide.util.Lookup;

/**
 * Keys used to access graph preferences.
 *
 * @author algol
 */
public final class ApplicationPreferenceKeys {

    /**
     * The directory where various user data is stored.
     * <p>
     * Note that this is separate from NbPreferences, which stores stuff in a mysterious place that the user doesn't
     * necessarily know about. Rather, this is a directory in an obvious that the user knows about and may access
     * outside of the application.
     *
     * @param prefs Application preferences.
     *
     * @return The user data directory.
     */
    public static String getUserDir(final Preferences prefs) {
        String userDir = prefs.get(USER_DIR, null);
        if (userDir == null) {
            userDir = getDefaultUserDir();
        }

        final File f = new File(userDir);
        if (!f.exists()) {
            if (!f.mkdirs()) {
                // TODO: warn the user.
            }
        } else if (!f.isDirectory()) {
            // TODO: warn the user.
        } else {
            // Do nothing
        }

        return userDir;
    }

    /**
     * Return the default user data directory.
     *
     * @return The default user data directory.
     */
    private static String getDefaultUserDir() {
        return new File(System.getProperty("user.home"), HOME_CONSTELLATION_DIR_DEFAULT).getPath();
    }

    /**
     * User directory.
     */
    public static final String USER_DIR = "userDir";
    public static final String USER_DIR_DEFAULT = getDefaultUserDir();

    /**
     * Autosave.
     */
    public static final String AUTOSAVE_ENABLED = "autosaveEnabled";
    public static final boolean AUTOSAVE_ENABLED_DEFAULT = true;
    public static final String AUTOSAVE_SCHEDULE = "autosaveSchedule";
    public static final int AUTOSAVE_SCHEDULE_DEFAULT = 5;

    /**
     * Whats New window.
     */
    public static final String TUTORIAL_ON_STARTUP = "tutorialMode";
    public static final boolean TUTORIAL_ON_STARTUP_DEFAULT = false;

    /**
     * Welcome window.
     */
    public static final String WELCOME_ON_STARTUP = "welcomeMode";
    public static final boolean WELCOME_ON_STARTUP_DEFAULT = true;

    /**
     * Web server listening port.
     */
    public static final String WEBSERVER_PORT = "webserverPort";
    public static final int WEBSERVER_PORT_DEFAULT = 1517;

    /**
     * Jupyter notebook directory.
     */
    public static final String JUPYTER_NOTEBOOK_DIR = "jupyterNotebookDir";
    public static final String HOME_CONSTELLATION_DIR_DEFAULT = ".CONSTELLATION";
    public static final String JUPYTER_NOTEBOOK_DIR_DEFAULT = new File(System.getProperty("user.home"), HOME_CONSTELLATION_DIR_DEFAULT).getPath();

    /**
     * File Save location.
     */
    public static final String FILE_OPEN_AND_SAVE_LOCATION = "fileOpenAndSaveLocation";

    /**
     * Enable/disable Spell Checking in SpellCheckingTextArea text fields.
     */
    public static final String ENABLE_SPELL_CHECKING = "enableSpellChecking";
    public static final boolean ENABLE_SPELL_CHECKING_DEFAULT = true;

    /**
     * A directory where the webserver can write files to emulate REST requests.
     *
     * @param prefs Application preferences.
     *
     * @return The rest directory.
     */
    public static String getRESTDir(final Preferences prefs) {
        String restDir = prefs.get(REST_DIR, "").trim();
        if (restDir.isEmpty()) {
            final RestDirectory rdir = Lookup.getDefault().lookup(RestDirectory.class);
            restDir = rdir.getRESTDirectory().toString();
        }

        final File f = new File(restDir);
        if (!f.exists()) {
            if (!f.mkdirs()) {
                // TODO: warn the user.
            }
        } else if (!f.isDirectory()) {
            // TODO: warn the user.
        } else {
            // Do nothing
        }

        return restDir;
    }

    /**
     * REST directory.
     */
    public static final String REST_DIR = "restDir";
    public static final String REST_DIR_DEFAULT = "";

    /**
     * REST API Python client auto-download.
     */
    public static final String PYTHON_REST_CLIENT_DOWNLOAD = "restPythonClientDownload";
    public static final boolean PYTHON_REST_CLIENT_DOWNLOAD_DEFAULT = true;

    /**
     * Output window preferences including font family, size and style.
     */
    public static final String OUTPUT2_PREFERENCE = "org/netbeans/core/output2";
    public static final String OUTPUT2_FONT_SIZE = "output.settings.font.size";
    public static final String OUTPUT2_FONT_SIZE_DEFAULT = "12";
    public static final String OUTPUT2_FONT_FAMILY = "output.settings.font.family";
    public static final String OUTPUT2_FONT_FAMILY_DEFAULT = "Dialog";

    /**
     * Charts.
     */
    public static final String CHART_DISPLAY = "chartDisplay";
    public static final String CHART_DISPLAY_CONSTELLATION = "constellation";
    public static final String CHART_DISPLAY_BROWSER = "browser";
    public static final String CHART_DISPLAY_DEFAULT = CHART_DISPLAY_CONSTELLATION;

    /**
     * Scripting.
     */
    public static final String DEFAULT_TEMPLATE = "defaultTemplate";
    public static final String DEFAULT_TEMPLATE_DEFAULT = null;

    /**
     * Quality Control View Priorities
     */
    public static final String RULE_PRIORITIES = "customRules";

    /**
     * Quality Control View Rule Enabled Statuses
     */
    public static final String RULE_ENABLED_STATUSES = "enabledRules";

    /**
     * Default Font.
     */
    public static final String FONT_PREFERENCES = "au/gov/asd/tac/constellation/preferences";
    public static final String FONT_FAMILY = "fontFamily";
    public static final String FONT_SIZE = "fontSize";
    public static final String FONT_FAMILY_DEFAULT = "Arial";
    public static final String FONT_SIZE_DEFAULT = "12";
   
    /**
     * Colorblind mode.
     */
    public static final String COLORBLIND_MODE_DEFAULT = "None";
    public static final String COLORBLIND_MODE = "colorblindMode";

    /**
     * Announcements banner.
     * <p>
     * There are two sets of announcements:
     * <ul>
     * <li>General announcements, read from {@link #getAnnouncementsUrl(Preferences)}. These are on by default and the
     * user can turn them off, or change the URL, in the options. The default URL points to GitHub, and can be changed
     * with {@code -J-D}{@value #DEFAULT_ANNOUNCEMENTS_URL_PROPERTY}{@code =...} in the application .conf file.</li>
     * <li>Admin announcements, read from {@code -J-D}{@value #ADMIN_ANNOUNCEMENTS_URL_PROPERTY}{@code =...}. These are
     * always shown when configured, and the user cannot turn them off.</li>
     * </ul>
     * Both sets are shown together by default. With {@code -J-D}{@value #COMBINED_ANNOUNCEMENTS_PROPERTY}{@code =false},
     * only the admin announcements are shown when there are any.
     * <p>
     * Development builds show announcements for every version. For testing,
     * {@code -J-D}{@value #ANNOUNCEMENTS_DEV_TEST_VERSION_PROPERTY}{@code =3.6.1} makes a development build show the
     * announcements that version would see.
     */
    public static final String ANNOUNCEMENTS_ENABLED = "announcementsEnabled";
    public static final boolean ANNOUNCEMENTS_ENABLED_DEFAULT = true;
    public static final String ANNOUNCEMENTS_URL = "announcementsUrl";
    public static final String ANNOUNCEMENTS_URL_DEFAULT = "https://raw.githubusercontent.com/constellation-app/constellation/master/announcements.json";
    public static final String DEFAULT_ANNOUNCEMENTS_URL_PROPERTY = "constellation.default.announcements.url";
    public static final String ADMIN_ANNOUNCEMENTS_URL_PROPERTY = "constellation.admin.announcements.url";
    public static final String COMBINED_ANNOUNCEMENTS_PROPERTY = "constellation.combined.announcements";
    public static final String ANNOUNCEMENTS_DEV_TEST_VERSION_PROPERTY = "constellation.announcements.devTestVersion";

    /**
     * The default URL for general announcements: {@value #DEFAULT_ANNOUNCEMENTS_URL_PROPERTY} if set, otherwise
     * {@link #ANNOUNCEMENTS_URL_DEFAULT}.
     *
     * @return The default general announcements URL.
     */
    public static String getDefaultAnnouncementsUrl() {
        final String value = System.getProperty(DEFAULT_ANNOUNCEMENTS_URL_PROPERTY);
        return value == null || value.isBlank() ? ANNOUNCEMENTS_URL_DEFAULT : value.trim();
    }

    /**
     * Whether the user wants general announcements (on by default).
     *
     * @param prefs Application preferences.
     * @return true if general announcements should be shown.
     */
    public static boolean isAnnouncementsEnabled(final Preferences prefs) {
        return prefs.getBoolean(ANNOUNCEMENTS_ENABLED, ANNOUNCEMENTS_ENABLED_DEFAULT);
    }

    /**
     * The URL to read general announcements from: the user's URL if set, otherwise the default.
     *
     * @param prefs Application preferences.
     * @return The general announcements URL.
     */
    public static String getAnnouncementsUrl(final Preferences prefs) {
        final String userUrl = prefs.get(ANNOUNCEMENTS_URL, null);
        return userUrl == null || userUrl.isBlank() ? getDefaultAnnouncementsUrl() : userUrl.trim();
    }

    /**
     * The URL or path to read admin announcements from, set with {@value #ADMIN_ANNOUNCEMENTS_URL_PROPERTY}.
     *
     * @return The admin announcements URL or path, or null if there are no admin announcements.
     */
    public static String getAdminAnnouncementsUrl() {
        final String value = System.getProperty(ADMIN_ANNOUNCEMENTS_URL_PROPERTY);
        return value == null || value.isBlank() ? null : value.trim();
    }

    /**
     * Whether admin and general announcements are shown together (the default). Only an explicit
     * {@value #COMBINED_ANNOUNCEMENTS_PROPERTY}=false turns this off.
     *
     * @return false if combining has been turned off, otherwise true.
     */
    public static boolean isCombinedAnnouncements() {
        final String value = System.getProperty(COMBINED_ANNOUNCEMENTS_PROPERTY);
        return value == null || !"false".equalsIgnoreCase(value.trim());
    }

    /**
     * The version a development build should be treated as when choosing announcements, set with
     * {@value #ANNOUNCEMENTS_DEV_TEST_VERSION_PROPERTY}. Only used by development builds; release builds always use
     * their own version.
     *
     * @return The version to test with, or null if not set.
     */
    public static String getAnnouncementsDevTestVersion() {
        final String value = System.getProperty(ANNOUNCEMENTS_DEV_TEST_VERSION_PROPERTY);
        return value == null || value.isBlank() ? null : value.trim();
    }

    private ApplicationPreferenceKeys() {
    }
}
