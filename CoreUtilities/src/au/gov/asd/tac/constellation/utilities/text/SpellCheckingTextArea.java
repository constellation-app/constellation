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
package au.gov.asd.tac.constellation.utilities.text;

import au.gov.asd.tac.constellation.preferences.ApplicationPreferenceKeys;
import javax.swing.Timer;
import java.time.Duration;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.prefs.PreferenceChangeEvent;
import java.util.prefs.Preferences;
import java.util.stream.Collectors;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.IndexRange;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.stage.Popup;
import org.apache.commons.lang3.StringUtils;
import org.fxmisc.richtext.InlineCssTextArea;
import org.fxmisc.richtext.util.UndoUtils;
import org.openide.util.NbPreferences;

/**
 * SpellCheckingTextArea is an InlineCssTextArea from the RichTextFX library with added methods for highlighting
 * spelling errors and some grammar errors.
 *
 * @author Auriga2
 */
public class SpellCheckingTextArea extends InlineCssTextArea {

    private static final Logger LOGGER = Logger.getLogger(SpellCheckingTextArea.class.getName());
    private static final Preferences PREFERENCES = NbPreferences.forModule(ApplicationPreferenceKeys.class);
    public static final double EXTRA_HEIGHT = 3;
    private static final Insets INSETS = new Insets(4, 8, 4, 8);

    private final SpellChecker spellChecker = new SpellChecker(this);
    private final CheckMenuItem toggleSpellCheckMenuItem = new CheckMenuItem("Turn On Spell Checking For This Text Area");
    private final SeparatorMenuItem separatorMenuItem = new SeparatorMenuItem();
    
    protected static final String UNDERLINE_AND_HIGHLIGHT_STYLE = "-rtfx-background-color:derive(yellow,-30%);"
            + "-rtfx-underline-color: red; "
            + "-rtfx-underline-dash-array: 2 2;"
            + "-rtfx-underline-width: 2.0;"
            + "-fx-fill: black;";

    private Double scrollValue = Double.valueOf(0);
    public static final int SCROLL_CHANGE_TIMER = 250;
    public static final int KEYBOARD_CHANGE_TIMER = 250;

    private int prevClampedScrollValue = -1; // Prevents infinite loop
    public static final float EPSILON = 0.1F;

    private final boolean doesTextAreaUseSpellCheck; // Seems odd to do for someone to use this class this way
    private boolean doesUserWantSpellCheckEnabled = true; // Whether the user wants the specific text box to have spellcheck
    private boolean useSpellCheck = true; // the final decision on whether or not to use spellchecking

    // TODO: remove when implementation is chosen
    final boolean isImplementationOne = true;

    public SpellCheckingTextArea(final boolean isSpellCheckEnabled) {
        this.doesTextAreaUseSpellCheck = isSpellCheckEnabled;

        final boolean spellcheckEnabledInPrefs = PREFERENCES.getBoolean(ApplicationPreferenceKeys.ENABLE_SPELL_CHECKING, ApplicationPreferenceKeys.ENABLE_SPELL_CHECKING_DEFAULT);

        if (isImplementationOne) {
            // Implementation 1
            useSpellCheck = doesTextAreaUseSpellCheck && spellcheckEnabledInPrefs && doesUserWantSpellCheckEnabled;
        } else {
            // Implementation 2
            doesUserWantSpellCheckEnabled = spellcheckEnabledInPrefs;
            useSpellCheck = doesTextAreaUseSpellCheck && doesUserWantSpellCheckEnabled;
        }

        // Listener for spellchecking preference
        PREFERENCES.addPreferenceChangeListener((final PreferenceChangeEvent evt) -> {
            handlePrefChange(evt.getKey());
        });

        this.setAutoHeight(false);
        this.setWrapText(true);
        this.setPadding(INSETS);
        final String css = SpellCheckingTextArea.class.getResource("SpellChecker.css").toExternalForm();
        this.getStylesheets().add(css);

        this.setOnMouseClicked((final MouseEvent event) -> {
            if (useSpellCheck && event.getButton() == MouseButton.PRIMARY && event.isStillSincePress()) {
                spellChecker.checkSpelling();
                spellChecker.popUpSuggestionsListAction(event);
            }
        });

        // Set the right click context 
        final ContextMenu contextMenu;
        if (isImplementationOne) {
            // Implementation 1
            contextMenu = addRightClickContextMenu(doesTextAreaUseSpellCheck && spellcheckEnabledInPrefs, spellcheckEnabledInPrefs);
        } else {
            // Implementation 2
            contextMenu = addRightClickContextMenu(true, spellcheckEnabledInPrefs);
        }

        this.setContextMenu(contextMenu);

        // May need to refactor exact type of timer, as this is java swing
        final Timer timer = new Timer(SCROLL_CHANGE_TIMER, e -> handleTimeout());
        timer.setRepeats(false);

        // Setup spellcheck to run after user stops typing
        this.multiPlainChanges()
                .successionEnds(Duration.ofMillis(KEYBOARD_CHANGE_TIMER))
                .subscribe(change -> {
                    if (useSpellCheck) {
                        spellChecker.checkSpelling();
                    }
                });

        // Setup highlighting to run after user stops scrolling
        estimatedScrollYProperty().addListener((obs, oldVal, newVal) -> {
            scrollValue = newVal;
            timer.restart(); // Resets the countdown on every change
        });
    }

    private void handleTimeout() {
        calculateVisibleIndices(scrollValue.intValue(), (int) getHeight(), (int) getTotalHeightEstimate());
    }

    private void handlePrefChange(final String prefKey) {
        if (!ApplicationPreferenceKeys.ENABLE_SPELL_CHECKING.equals(prefKey)) {
            return;
        }

        if (isImplementationOne) {
            // Implementation 1
            final boolean spellcheckEnabledInPrefs = PREFERENCES.getBoolean(ApplicationPreferenceKeys.ENABLE_SPELL_CHECKING, ApplicationPreferenceKeys.ENABLE_SPELL_CHECKING_DEFAULT);
            useSpellCheck = doesTextAreaUseSpellCheck && spellcheckEnabledInPrefs && doesUserWantSpellCheckEnabled;
            toggleSpellCheckMenuItem.setVisible(doesTextAreaUseSpellCheck && spellcheckEnabledInPrefs);
            separatorMenuItem.setVisible(doesTextAreaUseSpellCheck && spellcheckEnabledInPrefs);
        } else {
            // Implementation 2
            useSpellCheck = doesTextAreaUseSpellCheck && doesUserWantSpellCheckEnabled;
        }

        toggleSpellCheckMenuItem.setSelected(doesUserWantSpellCheckEnabled);

        if (!useSpellCheck) {
            clearStyles();
        }
    }

    public void forceRefreshVisibleText() {
        calculateVisibleIndices(scrollValue.intValue(), (int) getHeight(), (int) getTotalHeightEstimate(), true);
    }

    private void calculateVisibleIndices(final int scroll, final int height, final int estHeight) {
        calculateVisibleIndices(scroll, height, estHeight, false);
    }

    private void calculateVisibleIndices(final int scroll, final int height, final int estHeight, final boolean force) {
        // Helps mitigate infinite loop stuff
        if (!useSpellCheck || estHeight == 0) {
            return;
        }

        final int length = getText().length();
        final int textHeight = Math.max(height, estHeight - height); // seems to be a more accurate text height

        // Calculate what percent of the text box is currently viewable
        final float percentViewable = (float) height / textHeight;

        if (percentViewable >= 1F) {
            spellChecker.setVisibleIndices(0, length);
            return;
        }

        final float halfVisiblePercent = percentViewable / 2F;

        // Also clamp the scroll value, otherwise reaching the top or bottom will be wrong
        final int minScroll = Math.round(halfVisiblePercent * textHeight);
        final int maxScroll = textHeight - Math.round(halfVisiblePercent * textHeight);
        final int clampedScroll = Math.clamp(scroll, minScroll, maxScroll);

        if (!force && prevClampedScrollValue == clampedScroll) {
            return;
        }
        prevClampedScrollValue = clampedScroll;

        // How far down is the middle of the user's view (e.g 0.5 is half way down)
        final float viewMidPercent = (float) clampedScroll / textHeight;

        // Calculate what the lower and upper values of the "viewable percent" translate to as text indecies
        //final int viewMidindex = Math.round(length * viewMidPercent);
        final float lower = Math.max(0F, viewMidPercent - halfVisiblePercent - EPSILON);
        final float upper = Math.min(1F, viewMidPercent + halfVisiblePercent + EPSILON);

        final int firstVisibleIndex = Math.round(length * lower);
        final int lastVisibleIndex = Math.round(length * upper);

        spellChecker.setVisibleIndices(firstVisibleIndex, lastVisibleIndex);
    }

    public SpellCheckingTextArea(final boolean isSpellCheckEnabled, final String text) {
        this(isSpellCheckEnabled);
        setText(text);
    }

    public final void setText(final String text) {
        if (Platform.isFxApplicationThread()) {
            replaceText(text);
            return;
        }

        Platform.runLater(() -> replaceText(text));
    }

    /**
     * underline and highlight the text from start to end.
     *
     * @param start the index to start highlighting from
     * @param end the index to stop highlighting
     */
    protected void highlightText(final int start, final int end) {
        try {
            final String text = getText();
            if (StringUtils.isEmpty(text) || start > text.length() || end > text.length() || start < 0 || end < 0) {
                return;
            }
            setStyle(start, end, UNDERLINE_AND_HIGHLIGHT_STYLE);
        } catch (final IndexOutOfBoundsException ex) {
            // Happens rarely, race condition in setStyle
            LOGGER.log(Level.INFO, ex.getMessage(), ex);
        }
    }

    /**
     * underline and highlight multiple pieces of text from start to end.
     *
     * @param starts array of indexes to start highlighting from
     * @param ends array of indexes to stop highlighting
     */
    public void highlightTextMultiple(final int[] starts, final int[] ends) {
        if (!useSpellCheck) {
            return;
        }

        if (Platform.isFxApplicationThread()) {
            for (int i = 0; i < starts.length; i++) {
                highlightText(starts[i], ends[i]);
            }
            return;
        }

        Platform.runLater(() -> {
            for (int i = 0; i < starts.length; i++) {
                highlightText(starts[i], ends[i]);
            }
        });
    }

    /**
     * Clear any previous highlighting.
     */
    public void clearStyles() {
        if (Platform.isFxApplicationThread()) {
            clearStylesWithCatch();
            return;
        }

        Platform.runLater(() -> clearStylesWithCatch());
    }

    private void clearStylesWithCatch() {
        try {
            clearStyle(0, getLength());
        } catch (final IndexOutOfBoundsException ex) {
            // Happens rarely, race condition in clearStyle
            LOGGER.log(Level.INFO, ex.getMessage(), ex);
        }
    }

    public final void setTooltip(final Tooltip tooltip) {
        Tooltip.install(this, tooltip);
    }

    public final void setPromptText(final String promptText) {
        //TODO
    }

    private ContextMenu addRightClickContextMenu(final boolean showSpellCheckToggle, final boolean enableSpellChecking) {
        final ContextMenu contextMenu = new ContextMenu();

        final MenuItem undoMenuItem = new MenuItem("Undo");
        final MenuItem redoMenuItem = new MenuItem("Redo");
        final MenuItem cutMenuItem = new MenuItem("Cut");
        final MenuItem copyMenuItem = new MenuItem("Copy");
        final MenuItem pasteMenuItem = new MenuItem("Paste");
        final MenuItem deleteMenuItem = new MenuItem("Delete");
        final MenuItem selectAllMenuItem = new MenuItem("Select All");

        undoMenuItem.setOnAction(e -> this.undo());
        redoMenuItem.setOnAction(e -> this.redo());
        cutMenuItem.setOnAction(e -> this.cut());
        copyMenuItem.setOnAction(e -> this.copy());
        pasteMenuItem.setOnAction(e -> this.paste());
        deleteMenuItem.setOnAction(e -> this.deleteText(this.getSelection()));
        selectAllMenuItem.setOnAction(e -> this.selectAll());

        // CheckMenuItem to toggle turn On/Off Spell Checking. On by default
        toggleSpellCheckMenuItem.setVisible(showSpellCheckToggle);
        toggleSpellCheckMenuItem.setSelected(enableSpellChecking);

        toggleSpellCheckMenuItem.setOnAction(event -> {
            doesUserWantSpellCheckEnabled = toggleSpellCheckMenuItem.isSelected();

            if (isImplementationOne) {
                // Implementation 1
                final boolean spellcheckEnabledInPrefs = PREFERENCES.getBoolean(ApplicationPreferenceKeys.ENABLE_SPELL_CHECKING, ApplicationPreferenceKeys.ENABLE_SPELL_CHECKING_DEFAULT);
                useSpellCheck = doesTextAreaUseSpellCheck && spellcheckEnabledInPrefs && doesUserWantSpellCheckEnabled;
            } else {
                // Implementation 2
                useSpellCheck = doesTextAreaUseSpellCheck && doesUserWantSpellCheckEnabled;
            }

            if (doesUserWantSpellCheckEnabled) {
                spellChecker.checkSpellingForce();
            } else {
                spellChecker.clear();
                clearStyles();
            }
        });

        // avoid Undo redo of highlighting
        this.setUndoManager(UndoUtils.plainTextUndoManager(this));

        // Listener to enable/disable Undo and Redo menu items based on the undo stack
        this.getUndoManager().undoAvailableProperty().addListener((obs, oldValue, newValue) -> {
            undoMenuItem.setDisable(!(boolean) newValue);
        });

        this.getUndoManager().redoAvailableProperty().addListener((obs, oldValue, newValue) -> {
            redoMenuItem.setDisable(!(boolean) newValue);
        });

        // Bind the Cut, Copy and Delete menu item's disable property, to enable them only when there's a selection
        cutMenuItem.disableProperty().bind(getSelectionBinding());
        copyMenuItem.disableProperty().bind(getSelectionBinding());
        deleteMenuItem.disableProperty().bind(getSelectionBinding());

        contextMenu.getItems().addAll(toggleSpellCheckMenuItem, separatorMenuItem, undoMenuItem, redoMenuItem, cutMenuItem, copyMenuItem, pasteMenuItem, deleteMenuItem, selectAllMenuItem);
        return contextMenu;
    }

    private BooleanBinding getSelectionBinding() {
        return Bindings.createBooleanBinding(() -> {
            final IndexRange selectionRange = this.getSelection();
            return selectionRange == null || selectionRange.getLength() == 0;
        }, this.selectionProperty());
    }

    public void autoComplete(final List<String> suggestions) {
        final Popup popup = new Popup();
        popup.setWidth(this.getWidth());
        final ListView<String> listView = new ListView<>();
        listView.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, newValue) -> {
            if (newValue != null) {
                this.replaceText​(newValue);
            }
            popup.hide();
        });

        this.setOnKeyTyped((final KeyEvent event) -> {
            final String input = this.getText();
            popup.hide();
            popup.setAutoFix(true);
            popup.setAutoHide(true);
            popup.setHideOnEscape(true);
            popup.getContent().clear();
            listView.getItems().clear();

            if (StringUtils.isNotBlank(input) && !suggestions.isEmpty()) {
                final List<String> filteredSuggestions = suggestions.stream()
                        .filter(suggestion -> suggestion.toLowerCase().startsWith(input.toLowerCase()) && !suggestion.equals(input))
                        .collect(Collectors.toList());
                listView.setItems(FXCollections.observableArrayList(filteredSuggestions));

                popup.getContent().add(listView);

                Platform.runLater(() -> {
                    final ListCell<?> cell = (ListCell<?>) listView.lookup(".list-cell");
                    if (cell != null) {
                        listView.setPrefHeight(listView.getItems().size() * cell.getHeight() + EXTRA_HEIGHT);
                    }
                });

                // Show the popup under this text area
                if (!listView.getItems().isEmpty()) {
                    popup.show(this, this.localToScreen(0, 0).getX(), this.localToScreen(0, 0).getY() + this.heightProperty().getValue());
                }
            }
        });
    }
}
