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

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;
import java.util.Map;
import java.util.prefs.Preferences;
import javax.swing.JComponent;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import org.mockito.MockedConstruction;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.openide.util.HelpCtx;
import org.openide.util.NbPreferences;
import static org.testng.Assert.*;
import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 *
 * @author Quasar985
 */
public class ApplicationOptionsPanelControllerNGTest {
    
    @BeforeClass
    public static void setUpClass() throws Exception {
        // Not currently required
    }

    @AfterClass
    public static void tearDownClass() throws Exception {
        // Not currently required
    }

    @BeforeMethod
    public void setUpMethod() throws Exception {
        // Not currently required
    }

    @AfterMethod
    public void tearDownMethod() throws Exception {
        // Not currently required
    }

    /**
     * Test of getColorMask method, of class ApplicationOptionsPanelController.
     */
    @Test
    public void testGetColorMask() {
        System.out.println("getColorMask");

        final Map<String, boolean[]> expResultMap = Map.of(
                "Blue", new boolean[]{false, false, true},
                "Cyan", new boolean[]{false, true, true},
                "Green", new boolean[]{false, true, false},
                "Magenta", new boolean[]{true, false, true},
                "Red", new boolean[]{true, false, false},
                "Yellow", new boolean[]{true, true, false}
        );

        for (Map.Entry<String, boolean[]> pair : expResultMap.entrySet()) {
            String color = pair.getKey();
            boolean[] expResult = pair.getValue();
            boolean[] result = ApplicationOptionsPanelController.getColorMask(color);
            assertEquals(result, expResult);
        }
    }

    /**
     * Test of update method, of class ApplicationOptionsPanelController.
     */
    @Test
    public void testUpdate() {
        System.out.println("update");
        final ApplicationOptionsPanelController instance = new ApplicationOptionsPanelController();

        try (MockedConstruction<ApplicationOptionsPanel> mock = mockConstruction(ApplicationOptionsPanel.class)) {
            instance.update();

            // Get a list of all created mocks
            List<ApplicationOptionsPanel> constructed = mock.constructed();
            assertEquals(1, constructed.size());

            // Assert that created panel had run the following methods
            verify(constructed.get(0), times(1)).setUserDirectory(anyString());
            verify(constructed.get(0), times(1)).setAutosaveEnabled(anyBoolean());
            verify(constructed.get(0), times(1)).setAutosaveFrequency(anyInt());
            verify(constructed.get(0), times(1)).setWelcomeOnStartup(anyBoolean());
            verify(constructed.get(0), times(1)).setWhatsNewOnStartup(anyBoolean());
            verify(constructed.get(0), times(1)).setWebserverPort(anyInt());
            verify(constructed.get(0), times(1)).setNotebookDirectory(anyString());
            verify(constructed.get(0), times(1)).setRestDirectory(anyString());
            verify(constructed.get(0), times(1)).setDownloadPythonClient(anyBoolean());
            verify(constructed.get(0), times(1)).setCurrentFont(anyString());
            verify(constructed.get(0), times(1)).setFontSize(anyString());
            verify(constructed.get(0), times(1)).setColorModeSelection(anyString());
            verify(constructed.get(0), times(1)).setEnableSpellChecking(anyBoolean());
        }
    }

    /**
     * Test of applyChanges method, of class ApplicationOptionsPanelController.
     */
    @Test
    public void testApplyChanges() {
        System.out.println("applyChanges");

        final Preferences prefs = NbPreferences.forModule(ApplicationPreferenceKeys.class);

        try (MockedConstruction<ApplicationOptionsPanel> mockAP = mockConstruction(ApplicationOptionsPanel.class,
                (mockInstance, context) -> {
                    //implement method for mock so true is returned from isValid
                    when(mockInstance.getUserDirectory()).thenReturn(prefs.get(ApplicationPreferenceKeys.USER_DIR, ApplicationPreferenceKeys.USER_DIR_DEFAULT));
                    when(mockInstance.isAutosaveEnabled()).thenReturn(prefs.getBoolean(ApplicationPreferenceKeys.AUTOSAVE_ENABLED, ApplicationPreferenceKeys.AUTOSAVE_ENABLED_DEFAULT));
                    when(mockInstance.getAutosaveFrequency()).thenReturn(prefs.getInt(ApplicationPreferenceKeys.AUTOSAVE_SCHEDULE, ApplicationPreferenceKeys.AUTOSAVE_SCHEDULE_DEFAULT));
                    when(mockInstance.getAutosaveEditorFrequency()).thenReturn(prefs.getInt(ApplicationPreferenceKeys.AUTOSAVE_SCHEDULE, ApplicationPreferenceKeys.AUTOSAVE_SCHEDULE_DEFAULT));
                    when(mockInstance.isWelcomeOnStartupSelected()).thenReturn(prefs.getBoolean(ApplicationPreferenceKeys.WELCOME_ON_STARTUP, ApplicationPreferenceKeys.WELCOME_ON_STARTUP_DEFAULT));
                    when(mockInstance.isWhatsNewOnStartupSelected()).thenReturn(prefs.getBoolean(ApplicationPreferenceKeys.TUTORIAL_ON_STARTUP, ApplicationPreferenceKeys.TUTORIAL_ON_STARTUP_DEFAULT));
                    when(mockInstance.getWebserverPort()).thenReturn(prefs.getInt(ApplicationPreferenceKeys.WEBSERVER_PORT, ApplicationPreferenceKeys.WEBSERVER_PORT_DEFAULT));
                    when(mockInstance.getWebserverEditorPort()).thenReturn(prefs.getInt(ApplicationPreferenceKeys.WEBSERVER_PORT, ApplicationPreferenceKeys.WEBSERVER_PORT_DEFAULT));
                    when(mockInstance.getNotebookDirectory()).thenReturn(prefs.get(ApplicationPreferenceKeys.JUPYTER_NOTEBOOK_DIR, ApplicationPreferenceKeys.JUPYTER_NOTEBOOK_DIR_DEFAULT));
                    when(mockInstance.getRestDirectory()).thenReturn(prefs.get(ApplicationPreferenceKeys.REST_DIR, ApplicationPreferenceKeys.REST_DIR_DEFAULT));
                    when(mockInstance.isDownloadPythonClientSelected()).thenReturn(prefs.getBoolean(ApplicationPreferenceKeys.PYTHON_REST_CLIENT_DOWNLOAD, ApplicationPreferenceKeys.PYTHON_REST_CLIENT_DOWNLOAD_DEFAULT));
                    when(mockInstance.getCurrentFont()).thenReturn(prefs.get(ApplicationPreferenceKeys.FONT_FAMILY, ApplicationPreferenceKeys.FONT_FAMILY_DEFAULT));
                    when(mockInstance.getFontSize()).thenReturn(prefs.get(ApplicationPreferenceKeys.FONT_SIZE, ApplicationPreferenceKeys.FONT_SIZE_DEFAULT));
                    when(mockInstance.getFontEditorSize()).thenReturn(prefs.get(ApplicationPreferenceKeys.FONT_SIZE, ApplicationPreferenceKeys.FONT_SIZE_DEFAULT));
                    when(mockInstance.getColorModeSelection()).thenReturn(prefs.get(ApplicationPreferenceKeys.COLORBLIND_MODE, ApplicationPreferenceKeys.COLORBLIND_MODE_DEFAULT));
                    when(mockInstance.isEnableSpellCheckingSelected()).thenReturn(prefs.getBoolean(ApplicationPreferenceKeys.ENABLE_SPELL_CHECKING, ApplicationPreferenceKeys.ENABLE_SPELL_CHECKING_DEFAULT));
                    when(mockInstance.isAnnouncementsEnabled()).thenReturn(ApplicationPreferenceKeys.isAnnouncementsEnabled(prefs));
                    when(mockInstance.getAnnouncementsUrl()).thenReturn(ApplicationPreferenceKeys.getAnnouncementsUrl(prefs));
                }); MockedConstruction<PropertyChangeSupport> mockPCS = mockConstruction(PropertyChangeSupport.class)) {

            ApplicationOptionsPanelController instance = new ApplicationOptionsPanelController();
            instance.applyChanges();

            // Assert panel was created
            List<ApplicationOptionsPanel> constructedAP = mockAP.constructed();
            assertEquals(constructedAP.size(), 1);

            // Assert PCS was created
            List<PropertyChangeSupport> constructedPCS = mockPCS.constructed();
            assertEquals(constructedPCS.size(), 1);

            // Assert that these methods were run during isValid() and isChanged
            verify(constructedAP.get(0), times(2)).getUserDirectory();
            verify(constructedAP.get(0), times(1)).isAutosaveEnabled();
            verify(constructedAP.get(0), times(2)).getAutosaveFrequency();
            verify(constructedAP.get(0), times(2)).getAutosaveEditorFrequency();
            verify(constructedAP.get(0), times(1)).isWelcomeOnStartupSelected();
            verify(constructedAP.get(0), times(1)).isWhatsNewOnStartupSelected();
            verify(constructedAP.get(0), times(2)).getWebserverPort();
            verify(constructedAP.get(0), times(2)).getWebserverEditorPort();
            verify(constructedAP.get(0), times(2)).getNotebookDirectory();
            verify(constructedAP.get(0), times(2)).getRestDirectory();
            verify(constructedAP.get(0), times(1)).isDownloadPythonClientSelected();
            verify(constructedAP.get(0), times(2)).getCurrentFont();
            verify(constructedAP.get(0), times(2)).getFontSize();
            verify(constructedAP.get(0), times(2)).getFontEditorSize();
            verify(constructedAP.get(0), times(2)).getColorModeSelection();
            verify(constructedAP.get(0), times(1)).isEnableSpellCheckingSelected();
            verify(constructedAP.get(0), times(1)).isAnnouncementsEnabled();
            verify(constructedAP.get(0), times(1)).getAnnouncementsUrl();
        }
    }

    /**
     * Test of isValid method, of class ApplicationOptionsPanelController.
     */
    @Test
    public void testIsValid() {
        System.out.println("isValid Basic");
        ApplicationOptionsPanelController instance = new ApplicationOptionsPanelController();
        boolean expResult = false;

        try (MockedConstruction<ApplicationOptionsPanel> mockAP = mockConstruction(ApplicationOptionsPanel.class)) {
            boolean result = instance.isValid();
            assertEquals(result, expResult);

            // Get a list of all created mocks
            List<ApplicationOptionsPanel> constructed = mockAP.constructed();
            assertEquals(1, constructed.size());

            // Assert that created panel had run the following method
            verify(constructed.get(0), times(1)).getUserDirectory();
            // Assert that created panel had NOT run the following methods, as the first is false
            verify(constructed.get(0), times(0)).getAutosaveFrequency();
            verify(constructed.get(0), times(0)).getWebserverPort();
            verify(constructed.get(0), times(0)).getNotebookDirectory();
            verify(constructed.get(0), times(0)).getRestDirectory();
            verify(constructed.get(0), times(0)).getCurrentFont();
            verify(constructed.get(0), times(0)).getFontSize();
            verify(constructed.get(0), times(0)).getColorModeSelection();
            verify(constructed.get(0), times(0)).isEnableSpellCheckingSelected();
        }
    }

    /**
     * Test of isValid method, of class ApplicationOptionsPanelController.
     */
    @Test
    public void testIsValidAllValid() {
        System.out.println("isValid All Valid");
        ApplicationOptionsPanelController instance = new ApplicationOptionsPanelController();
        boolean expResult = true;

        try (MockedConstruction<ApplicationOptionsPanel> mockAP = mockConstruction(ApplicationOptionsPanel.class,
                (mockInstance, context) -> {
                    //implement method for mock so true is returned from isValid
                    when(mockInstance.getUserDirectory()).thenReturn("");
                    when(mockInstance.getAutosaveFrequency()).thenReturn(1);
                    when(mockInstance.getAutosaveEditorFrequency()).thenReturn(1);
                    when(mockInstance.getWebserverPort()).thenReturn(1);
                    when(mockInstance.getWebserverEditorPort()).thenReturn(1);
                    when(mockInstance.getNotebookDirectory()).thenReturn("");
                    when(mockInstance.getRestDirectory()).thenReturn("");
                    when(mockInstance.getCurrentFont()).thenReturn("");
                    when(mockInstance.getFontSize()).thenReturn("");
                    when(mockInstance.getFontEditorSize()).thenReturn("");
                    when(mockInstance.getColorModeSelection()).thenReturn("");
                })) {

            boolean result = instance.isValid();
            assertEquals(result, expResult);

            // Get a list of all created mocks
            List<ApplicationOptionsPanel> constructed = mockAP.constructed();
            assertEquals(1, constructed.size());

            // Assert that created panel had run the following methods
            verify(constructed.get(0), times(1)).getUserDirectory();
            verify(constructed.get(0), times(1)).getAutosaveFrequency();
            verify(constructed.get(0), times(1)).getAutosaveEditorFrequency();
            verify(constructed.get(0), times(1)).getWebserverPort();
            verify(constructed.get(0), times(1)).getWebserverEditorPort();
            verify(constructed.get(0), times(1)).getNotebookDirectory();
            verify(constructed.get(0), times(1)).getRestDirectory();
            verify(constructed.get(0), times(1)).getCurrentFont();
            verify(constructed.get(0), times(1)).getFontSize();
            verify(constructed.get(0), times(1)).getFontEditorSize();
            verify(constructed.get(0), times(1)).getColorModeSelection();
        }
    }

    /**
     * Test of isValid method, of class ApplicationOptionsPanelController.
     * Call the isValid method x times (according to the number property
     * conditions to test) and for each iteration, allow one more condition
     * to return true, so that eventually all get methods are tested.
     */
    @Test
    public void testIsValidManyCombo() {
        System.out.println("isValid Many Combos");

        for (int i = 0; i <= 11; i++) {
            // To use value of i in lambda, it needs to be final
            final int index = i;
            // Value should be false for all but the last iteration
            final boolean expResult = (i == 11);

            try (MockedConstruction<ApplicationOptionsPanel> mockAP = mockConstruction(ApplicationOptionsPanel.class,
                    (mockInstance, context) -> {
                        //implement methods
                        when(mockInstance.getUserDirectory()).thenReturn((index > 0) ? "" : null);
                        when(mockInstance.getAutosaveFrequency()).thenReturn((index > 1) ? 1 : 0);
                        when(mockInstance.getAutosaveEditorFrequency()).thenReturn((index > 2) ? 1 : 0);//
                        when(mockInstance.getWebserverPort()).thenReturn((index > 3) ? 1 : 0);
                        when(mockInstance.getWebserverEditorPort()).thenReturn((index > 4) ? 1 : 0);
                        when(mockInstance.getNotebookDirectory()).thenReturn((index > 5) ? "" : null);//
                        when(mockInstance.getRestDirectory()).thenReturn((index > 6) ? "" : null);
                        when(mockInstance.getCurrentFont()).thenReturn((index > 7) ? "" : null);
                        when(mockInstance.getFontSize()).thenReturn((index > 8) ? "" : null);
                        when(mockInstance.getFontEditorSize()).thenReturn((index > 9) ? "" : null);//
                        when(mockInstance.getColorModeSelection()).thenReturn((index > 10) ? "" : null);
                    })) {

                ApplicationOptionsPanelController instance = new ApplicationOptionsPanelController();
                boolean result = instance.isValid();
                assertEquals(result, expResult);

                // Get a list of all created mocks
                List<ApplicationOptionsPanel> constructed = mockAP.constructed();
                assertEquals(constructed.size(), 1);
                
                // Assert that created panel had run the following methods
                verify(constructed.get(0), times(1)).getUserDirectory();
                verify(constructed.get(0), times((index > 0) ? 1 : 0)).getAutosaveFrequency();
                verify(constructed.get(0), times((index > 1) ? 1 : 0)).getAutosaveEditorFrequency();
                verify(constructed.get(0), times((index > 2) ? 1 : 0)).getWebserverPort();
                verify(constructed.get(0), times((index > 3) ? 1 : 0)).getWebserverEditorPort();
                verify(constructed.get(0), times((index > 4) ? 1 : 0)).getNotebookDirectory();
                verify(constructed.get(0), times((index > 5) ? 1 : 0)).getRestDirectory();
                verify(constructed.get(0), times((index > 6) ? 1 : 0)).getCurrentFont();
                verify(constructed.get(0), times((index > 7) ? 1 : 0)).getFontSize();
                verify(constructed.get(0), times((index > 8) ? 1 : 0)).getFontEditorSize();
                verify(constructed.get(0), times((index > 9) ? 1 : 0)).getColorModeSelection();
            }
        }
    }

    /**
     * Test of isChanged method, of class ApplicationOptionsPanelController.
     */
    @Test
    public void testIsChanged() {
        System.out.println("isChanged Basic");
        ApplicationOptionsPanelController instance = new ApplicationOptionsPanelController();
        boolean expResult = true;

        try (MockedConstruction<ApplicationOptionsPanel> mock = mockConstruction(ApplicationOptionsPanel.class,
                (mockInstance, context) -> {
                    //implement method for mock so null isn't returned
                    when(mockInstance.getUserDirectory()).thenReturn("");
                })) {

            boolean result = instance.isChanged();
            assertEquals(result, expResult);

            // Get a list of all created mocks
            List<ApplicationOptionsPanel> constructed = mock.constructed();
            assertEquals(1, constructed.size());

            // Assert that created panel had run the following method
            verify(constructed.get(0), times(1)).getUserDirectory();
            // Assert that created panel had NOT run the following methods, as the first is false
            verify(constructed.get(0), times(0)).isAutosaveEnabled();
            verify(constructed.get(0), times(0)).getAutosaveFrequency();
            verify(constructed.get(0), times(0)).isWelcomeOnStartupSelected();
            verify(constructed.get(0), times(0)).isWhatsNewOnStartupSelected();
            verify(constructed.get(0), times(0)).getWebserverPort();
            verify(constructed.get(0), times(0)).getNotebookDirectory();
            verify(constructed.get(0), times(0)).getRestDirectory();
            verify(constructed.get(0), times(0)).isDownloadPythonClientSelected();
            verify(constructed.get(0), times(0)).getCurrentFont();
            verify(constructed.get(0), times(0)).getFontSize();
            verify(constructed.get(0), times(0)).getColorModeSelection();
            verify(constructed.get(0), times(0)).isEnableSpellCheckingSelected();
        }
    }

    /**
     * Test of isChanged method, of class ApplicationOptionsPanelController.
     */
    @Test
    public void testIsChangedAll() {
        System.out.println("isChanged False");
        ApplicationOptionsPanelController instance = new ApplicationOptionsPanelController();
        final Preferences prefs = NbPreferences.forModule(ApplicationPreferenceKeys.class);

        boolean expResult = false;

        try (MockedConstruction<ApplicationOptionsPanel> mock = mockConstruction(ApplicationOptionsPanel.class,
                (mockInstance, context) -> {
                    //implement methods for mock so false is returned from isChanged
                    when(mockInstance.getUserDirectory()).thenReturn(prefs.get(ApplicationPreferenceKeys.USER_DIR, ApplicationPreferenceKeys.USER_DIR_DEFAULT));
                    when(mockInstance.isAutosaveEnabled()).thenReturn(prefs.getBoolean(ApplicationPreferenceKeys.AUTOSAVE_ENABLED, ApplicationPreferenceKeys.AUTOSAVE_ENABLED_DEFAULT));
                    when(mockInstance.getAutosaveFrequency()).thenReturn(prefs.getInt(ApplicationPreferenceKeys.AUTOSAVE_SCHEDULE, ApplicationPreferenceKeys.AUTOSAVE_SCHEDULE_DEFAULT));
                    when(mockInstance.getAutosaveEditorFrequency()).thenReturn(prefs.getInt(ApplicationPreferenceKeys.AUTOSAVE_SCHEDULE, ApplicationPreferenceKeys.AUTOSAVE_SCHEDULE_DEFAULT));
                    when(mockInstance.isWelcomeOnStartupSelected()).thenReturn(prefs.getBoolean(ApplicationPreferenceKeys.WELCOME_ON_STARTUP, ApplicationPreferenceKeys.WELCOME_ON_STARTUP_DEFAULT));
                    when(mockInstance.isWhatsNewOnStartupSelected()).thenReturn(prefs.getBoolean(ApplicationPreferenceKeys.TUTORIAL_ON_STARTUP, ApplicationPreferenceKeys.TUTORIAL_ON_STARTUP_DEFAULT));
                    when(mockInstance.getWebserverPort()).thenReturn(prefs.getInt(ApplicationPreferenceKeys.WEBSERVER_PORT, ApplicationPreferenceKeys.WEBSERVER_PORT_DEFAULT));
                    when(mockInstance.getWebserverEditorPort()).thenReturn(prefs.getInt(ApplicationPreferenceKeys.WEBSERVER_PORT, ApplicationPreferenceKeys.WEBSERVER_PORT_DEFAULT));
                    when(mockInstance.getNotebookDirectory()).thenReturn(prefs.get(ApplicationPreferenceKeys.JUPYTER_NOTEBOOK_DIR, ApplicationPreferenceKeys.JUPYTER_NOTEBOOK_DIR_DEFAULT));
                    when(mockInstance.getRestDirectory()).thenReturn(prefs.get(ApplicationPreferenceKeys.REST_DIR, ApplicationPreferenceKeys.REST_DIR_DEFAULT));
                    when(mockInstance.isDownloadPythonClientSelected()).thenReturn(prefs.getBoolean(ApplicationPreferenceKeys.PYTHON_REST_CLIENT_DOWNLOAD, ApplicationPreferenceKeys.PYTHON_REST_CLIENT_DOWNLOAD_DEFAULT));
                    when(mockInstance.getCurrentFont()).thenReturn(prefs.get(ApplicationPreferenceKeys.FONT_FAMILY, ApplicationPreferenceKeys.FONT_FAMILY_DEFAULT));
                    when(mockInstance.getFontSize()).thenReturn(prefs.get(ApplicationPreferenceKeys.FONT_SIZE, ApplicationPreferenceKeys.FONT_SIZE_DEFAULT));
                    when(mockInstance.getFontEditorSize()).thenReturn(prefs.get(ApplicationPreferenceKeys.FONT_SIZE, ApplicationPreferenceKeys.FONT_SIZE_DEFAULT));
                    when(mockInstance.getColorModeSelection()).thenReturn(prefs.get(ApplicationPreferenceKeys.COLORBLIND_MODE, ApplicationPreferenceKeys.COLORBLIND_MODE_DEFAULT));
                    when(mockInstance.isEnableSpellCheckingSelected()).thenReturn(prefs.getBoolean(ApplicationPreferenceKeys.ENABLE_SPELL_CHECKING, ApplicationPreferenceKeys.ENABLE_SPELL_CHECKING_DEFAULT));
                    when(mockInstance.isAnnouncementsEnabled()).thenReturn(ApplicationPreferenceKeys.isAnnouncementsEnabled(prefs));
                    when(mockInstance.getAnnouncementsUrl()).thenReturn(ApplicationPreferenceKeys.getAnnouncementsUrl(prefs));
                })) {

            boolean result = instance.isChanged();
            assertEquals(result, expResult);

            // Get a list of all created mocks
            List<ApplicationOptionsPanel> constructed = mock.constructed();
            assertEquals(1, constructed.size());

            // Assert that created panel had run the following methods
            verify(constructed.get(0), times(1)).getUserDirectory();
            verify(constructed.get(0), times(1)).isAutosaveEnabled();
            verify(constructed.get(0), times(1)).getAutosaveFrequency();
            verify(constructed.get(0), times(1)).isWelcomeOnStartupSelected();
            verify(constructed.get(0), times(1)).isWhatsNewOnStartupSelected();
            verify(constructed.get(0), times(1)).getWebserverPort();
            verify(constructed.get(0), times(1)).getNotebookDirectory();
            verify(constructed.get(0), times(1)).getRestDirectory();
            verify(constructed.get(0), times(1)).isDownloadPythonClientSelected();
            verify(constructed.get(0), times(1)).getCurrentFont();
            verify(constructed.get(0), times(1)).getFontSize();
            verify(constructed.get(0), times(1)).getColorModeSelection();
            verify(constructed.get(0), times(1)).isEnableSpellCheckingSelected();
            verify(constructed.get(0), times(1)).isAnnouncementsEnabled();
            verify(constructed.get(0), times(1)).getAnnouncementsUrl();
        }
    }

    /**
     * Test of isChanged method, of class ApplicationOptionsPanelController.
     * Call the isChanged method x times (according to the number property
     * conditions to test) and for each iteration, allow one more condition
     * to return true, so that eventually all get methods are tested.
     */
    @Test
    public void testIsChangedManyCombo() {
        System.out.println("isChanged Many Combinations");

        final Preferences prefs = NbPreferences.forModule(ApplicationPreferenceKeys.class);

        for (int i = 0; i <= 18; i++) {
            // To use value of i in lambda, it needs to be final
            final int index = i;
            // Expected result should be true for all but the final iteration
            boolean expResult = (i != 18);

            try (MockedConstruction<ApplicationOptionsPanel> mock = mockConstruction(ApplicationOptionsPanel.class,
                    (mockInstance, context) -> {
                        //implement methods for mock
                        when(mockInstance.getUserDirectory()).thenReturn((index > 0) ? prefs.get(ApplicationPreferenceKeys.USER_DIR, ApplicationPreferenceKeys.USER_DIR_DEFAULT) : "");
                        when(mockInstance.isAutosaveEnabled()).thenReturn((index > 1) ? prefs.getBoolean(ApplicationPreferenceKeys.AUTOSAVE_ENABLED, ApplicationPreferenceKeys.AUTOSAVE_ENABLED_DEFAULT) : !prefs.getBoolean(ApplicationPreferenceKeys.AUTOSAVE_ENABLED, ApplicationPreferenceKeys.AUTOSAVE_ENABLED_DEFAULT));
                        when(mockInstance.getAutosaveFrequency()).thenReturn((index > 2) ? prefs.getInt(ApplicationPreferenceKeys.AUTOSAVE_SCHEDULE, ApplicationPreferenceKeys.AUTOSAVE_SCHEDULE_DEFAULT) : prefs.getInt(ApplicationPreferenceKeys.AUTOSAVE_SCHEDULE, ApplicationPreferenceKeys.AUTOSAVE_SCHEDULE_DEFAULT) - 1);
                        when(mockInstance.getAutosaveEditorFrequency()).thenReturn((index > 3) ? prefs.getInt(ApplicationPreferenceKeys.AUTOSAVE_SCHEDULE, ApplicationPreferenceKeys.AUTOSAVE_SCHEDULE_DEFAULT) : prefs.getInt(ApplicationPreferenceKeys.AUTOSAVE_SCHEDULE, ApplicationPreferenceKeys.AUTOSAVE_SCHEDULE_DEFAULT) - 1);
                        when(mockInstance.isWelcomeOnStartupSelected()).thenReturn((index > 4) ? prefs.getBoolean(ApplicationPreferenceKeys.WELCOME_ON_STARTUP, ApplicationPreferenceKeys.WELCOME_ON_STARTUP_DEFAULT) : !prefs.getBoolean(ApplicationPreferenceKeys.WELCOME_ON_STARTUP, ApplicationPreferenceKeys.WELCOME_ON_STARTUP_DEFAULT));
                        when(mockInstance.isWhatsNewOnStartupSelected()).thenReturn((index > 5) ? prefs.getBoolean(ApplicationPreferenceKeys.TUTORIAL_ON_STARTUP, ApplicationPreferenceKeys.TUTORIAL_ON_STARTUP_DEFAULT) : !prefs.getBoolean(ApplicationPreferenceKeys.TUTORIAL_ON_STARTUP, ApplicationPreferenceKeys.TUTORIAL_ON_STARTUP_DEFAULT));

                        when(mockInstance.getWebserverPort()).thenReturn((index > 6) ? prefs.getInt(ApplicationPreferenceKeys.WEBSERVER_PORT, ApplicationPreferenceKeys.WEBSERVER_PORT_DEFAULT) : prefs.getInt(ApplicationPreferenceKeys.WEBSERVER_PORT, ApplicationPreferenceKeys.WEBSERVER_PORT_DEFAULT) - 1);
                        when(mockInstance.getWebserverEditorPort()).thenReturn((index > 7) ? prefs.getInt(ApplicationPreferenceKeys.WEBSERVER_PORT, ApplicationPreferenceKeys.WEBSERVER_PORT_DEFAULT) : prefs.getInt(ApplicationPreferenceKeys.WEBSERVER_PORT, ApplicationPreferenceKeys.WEBSERVER_PORT_DEFAULT) - 1);
                        when(mockInstance.getNotebookDirectory()).thenReturn((index > 8) ? prefs.get(ApplicationPreferenceKeys.JUPYTER_NOTEBOOK_DIR, ApplicationPreferenceKeys.JUPYTER_NOTEBOOK_DIR_DEFAULT) : "");
                        when(mockInstance.getRestDirectory()).thenReturn((index > 9) ? prefs.get(ApplicationPreferenceKeys.REST_DIR, ApplicationPreferenceKeys.REST_DIR_DEFAULT) : "fail");
                        when(mockInstance.isDownloadPythonClientSelected()).thenReturn((index > 10) ? prefs.getBoolean(ApplicationPreferenceKeys.PYTHON_REST_CLIENT_DOWNLOAD, ApplicationPreferenceKeys.PYTHON_REST_CLIENT_DOWNLOAD_DEFAULT) : !prefs.getBoolean(ApplicationPreferenceKeys.PYTHON_REST_CLIENT_DOWNLOAD, ApplicationPreferenceKeys.PYTHON_REST_CLIENT_DOWNLOAD_DEFAULT));
                        when(mockInstance.getCurrentFont()).thenReturn((index > 11) ? prefs.get(ApplicationPreferenceKeys.FONT_FAMILY, ApplicationPreferenceKeys.FONT_FAMILY_DEFAULT) : "");

                        when(mockInstance.getFontSize()).thenReturn((index > 12) ? prefs.get(ApplicationPreferenceKeys.FONT_SIZE, ApplicationPreferenceKeys.FONT_SIZE_DEFAULT) : "");
                        when(mockInstance.getFontEditorSize()).thenReturn((index > 13) ? prefs.get(ApplicationPreferenceKeys.FONT_SIZE, ApplicationPreferenceKeys.FONT_SIZE_DEFAULT) : "");
                        when(mockInstance.getColorModeSelection()).thenReturn((index > 14) ? prefs.get(ApplicationPreferenceKeys.COLORBLIND_MODE, ApplicationPreferenceKeys.COLORBLIND_MODE_DEFAULT) : "");
                        when(mockInstance.isEnableSpellCheckingSelected()).thenReturn((index > 15) ? prefs.getBoolean(ApplicationPreferenceKeys.ENABLE_SPELL_CHECKING, ApplicationPreferenceKeys.ENABLE_SPELL_CHECKING_DEFAULT) : !prefs.getBoolean(ApplicationPreferenceKeys.ENABLE_SPELL_CHECKING, ApplicationPreferenceKeys.ENABLE_SPELL_CHECKING_DEFAULT));
                        when(mockInstance.isAnnouncementsEnabled()).thenReturn((index > 16) ? ApplicationPreferenceKeys.isAnnouncementsEnabled(prefs) : !ApplicationPreferenceKeys.isAnnouncementsEnabled(prefs));
                        when(mockInstance.getAnnouncementsUrl()).thenReturn((index > 17) ? ApplicationPreferenceKeys.getAnnouncementsUrl(prefs) : "https://other.example/announcements.json");
                    })) {

                ApplicationOptionsPanelController instance = new ApplicationOptionsPanelController();
                boolean result = instance.isChanged();
                assertEquals(result, expResult);

                // Get a list of all created mocks
                List<ApplicationOptionsPanel> constructed = mock.constructed();
                assertEquals(constructed.size(), 1);

                // Assert that created panel had run the following methods
                verify(constructed.get(0), times(1)).getUserDirectory();
                verify(constructed.get(0), times((index > 0) ? 1 : 0)).isAutosaveEnabled();
                verify(constructed.get(0), times((index > 1) ? 1 : 0)).getAutosaveFrequency();
                verify(constructed.get(0), times((index > 2) ? 1 : 0)).getAutosaveEditorFrequency();
                verify(constructed.get(0), times((index > 3) ? 1 : 0)).isWelcomeOnStartupSelected();
                verify(constructed.get(0), times((index > 4) ? 1 : 0)).isWhatsNewOnStartupSelected();
                verify(constructed.get(0), times((index > 5) ? 1 : 0)).getWebserverPort();
                verify(constructed.get(0), times((index > 6) ? 1 : 0)).getWebserverEditorPort();
                verify(constructed.get(0), times((index > 7) ? 1 : 0)).getNotebookDirectory();
                verify(constructed.get(0), times((index > 8) ? 1 : 0)).getRestDirectory();
                verify(constructed.get(0), times((index > 9) ? 1 : 0)).isDownloadPythonClientSelected();
                verify(constructed.get(0), times((index > 10) ? 1 : 0)).getCurrentFont();
                verify(constructed.get(0), times((index > 11) ? 1 : 0)).getFontSize();
                verify(constructed.get(0), times((index > 12) ? 1 : 0)).getFontEditorSize();
                verify(constructed.get(0), times((index > 13) ? 1 : 0)).getColorModeSelection();
                verify(constructed.get(0), times((index > 14) ? 1 : 0)).isEnableSpellCheckingSelected();
                verify(constructed.get(0), times((index > 15) ? 1 : 0)).isAnnouncementsEnabled();
                verify(constructed.get(0), times((index > 15) ? 1 : 0)).getAnnouncementsUrl();
            }
        }
    }

    /**
     * Test of addPropertyChangeListener method, of class ApplicationOptionsPanelController.
     */
    @Test
    public void testAddPropertyChangeListener() {
        System.out.println("addPropertyChangeListener");
        PropertyChangeListener l = null;

        try (MockedConstruction<PropertyChangeSupport> mock = mockConstruction(PropertyChangeSupport.class)) {
            ApplicationOptionsPanelController instance = new ApplicationOptionsPanelController();
            instance.addPropertyChangeListener(l);

            // Assert that pcs was made 
            List<PropertyChangeSupport> constructed = mock.constructed();
            assertEquals(constructed.size(), 1);

            verify(constructed.get(0), times(1)).addPropertyChangeListener(l);
        }
    }

    /**
     * Test of removePropertyChangeListener method, of class ApplicationOptionsPanelController.
     */
    @Test
    public void testRemovePropertyChangeListener() {
        System.out.println("removePropertyChangeListener");
        PropertyChangeListener l = null;

        try (MockedConstruction<PropertyChangeSupport> mock = mockConstruction(PropertyChangeSupport.class)) {
            ApplicationOptionsPanelController instance = new ApplicationOptionsPanelController();
            instance.removePropertyChangeListener(l);

            // Assert that pcs was made 
            List<PropertyChangeSupport> constructed = mock.constructed();
            assertEquals(constructed.size(), 1);

            verify(constructed.get(0), times(1)).removePropertyChangeListener(l);
        }
    }

    /**
     * Test of getComponent method, of class ApplicationOptionsPanelController.
     */
    @Test
    public void testGetComponent() {
        System.out.println("getComponent");
        ApplicationOptionsPanelController instance = new ApplicationOptionsPanelController();

        JComponent result = instance.getComponent(null);
        assertEquals(result.getClass(), ApplicationOptionsPanel.class);
    }

    /**
     * Test of getHelpCtx method, of class ApplicationOptionsPanelController.
     */
    @Test
    public void testGetHelpCtx() {
        System.out.println("getHelpCtx");
        ApplicationOptionsPanelController instance = new ApplicationOptionsPanelController();

        HelpCtx result = instance.getHelpCtx();
        assertEquals(result.getClass(), HelpCtx.class);
    }
}
