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
package au.gov.asd.tac.constellation.functionality.startup;

import au.gov.asd.tac.constellation.utilities.banner.BannerMessage;
import au.gov.asd.tac.constellation.utilities.banner.BannerProvider;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;
import org.testng.SkipException;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * Tests for {@link BannerManager}.
 *
 * @author daceiankelly
 */
public class BannerManagerNGTest {

    private Preferences prefs;

    @BeforeMethod
    public void setUpMethod() {
        prefs = Preferences.userRoot().node("constellation-test-banner-manager-" + UUID.randomUUID());
    }

    @AfterMethod
    public void tearDownMethod() throws BackingStoreException {
        prefs.removeNode();
    }

    private static BannerMessage message(final String id, final boolean important) {
        return new BannerMessage(id, "Message " + id, null, null, important, null);
    }

    private static List<BannerMessage> messages(final int count) {
        final List<BannerMessage> result = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            result.add(message("m" + i, false));
        }
        return result;
    }

    private static List<String> ids(final List<BannerMessage> messages) {
        return messages.stream().map(BannerMessage::getId).toList();
    }

    /**
     * A provider with a fixed list of messages.
     */
    private static BannerProvider provider(final List<BannerMessage> messages) {
        return () -> messages;
    }

    private BannerManager manager(final BannerProvider... providers) {
        return new BannerManager(List.of(providers), prefs);
    }

    private static List<String> rowIds(final BannerManager manager) {
        final List<String> ids = new ArrayList<>();
        for (final Component row : manager.getPanel().getComponents()) {
            ids.add(row.getName().substring(BannerManager.ROW_NAME_PREFIX.length()));
        }
        return ids;
    }

    private static JLabel findDismiss(final Container row) {
        for (final Component c : row.getComponents()) {
            if (BannerManager.DISMISS_NAME.equals(c.getName())) {
                return (JLabel) c;
            }
        }
        return null;
    }

    // ---- choosing what to show ----

    @Test
    public void selectNoMessages() {
        assertTrue(BannerManager.select(List.of(), Set.of()).isEmpty());
    }

    @Test
    public void selectOneMessage() {
        assertEquals(ids(BannerManager.select(messages(1), Set.of())), List.of("m1"));
    }

    @Test
    public void selectThreeMessages() {
        assertEquals(ids(BannerManager.select(messages(3), Set.of())), List.of("m1", "m2", "m3"));
    }

    @Test
    public void selectLimitsToThree() {
        assertEquals(BannerManager.MAX_ROWS, 3);
        assertEquals(ids(BannerManager.select(messages(5), Set.of())), List.of("m1", "m2", "m3"));
    }

    @Test
    public void selectPutsImportantFirstAndKeepsOrderOtherwise() {
        final List<BannerMessage> all = List.of(message("a", false), message("b", true), message("c", false), message("d", true));
        assertEquals(ids(BannerManager.select(all, Set.of())), List.of("b", "d", "a"));
    }

    @Test
    public void selectImportantBeyondTheLimitStillShown() {
        final List<BannerMessage> all = new ArrayList<>(messages(5));
        all.add(message("critical", true));
        assertEquals(ids(BannerManager.select(all, Set.of())), List.of("critical", "m1", "m2"));
    }

    @Test
    public void selectHidesDismissedNonImportant() {
        assertEquals(ids(BannerManager.select(messages(3), Set.of("m2"))), List.of("m1", "m3"));
    }

    @Test
    public void selectDismissedMakesRoomForTheNextMessage() {
        assertEquals(ids(BannerManager.select(messages(5), Set.of("m1"))), List.of("m2", "m3", "m4"));
    }

    @Test
    public void selectNeverHidesImportant() {
        assertEquals(ids(BannerManager.select(List.of(message("critical", true)), Set.of("critical"))), List.of("critical"));
    }

    @Test
    public void selectDropsDuplicateIds() {
        final List<BannerMessage> all = List.of(message("a", false), message("a", false), message("b", false));
        assertEquals(ids(BannerManager.select(all, Set.of())), List.of("a", "b"));
    }

    // ---- building the banner ----

    @Test
    public void noMessagesTakesNoSpace() {
        final BannerManager manager = manager(provider(List.of()));
        manager.refresh();
        assertFalse(manager.getPanel().isVisible());
        assertEquals(manager.getPanel().getComponentCount(), 0);
        assertEquals(manager.getBannerHeight(), 0);
    }

    @Test
    public void noProvidersTakesNoSpace() {
        final BannerManager manager = manager();
        manager.refresh();
        assertEquals(manager.getBannerHeight(), 0);
    }

    @Test
    public void oneBanner() {
        final BannerManager manager = manager(provider(List.of(
                new BannerMessage("x", "Merry Christmas!", Color.GREEN, Color.WHITE, false, null))));
        manager.refresh();

        assertTrue(manager.getPanel().isVisible());
        assertEquals(rowIds(manager), List.of("x"));
        assertEquals(manager.getBannerHeight(), 16);

        final JPanel row = (JPanel) manager.getPanel().getComponent(0);
        assertEquals(row.getBackground(), Color.GREEN);
        final JLabel label = (JLabel) ((BorderLayout) row.getLayout()).getLayoutComponent(BorderLayout.CENTER);
        assertEquals(label.getText(), "Merry Christmas!");
        assertEquals(label.getForeground(), Color.WHITE);
    }

    @Test
    public void threeBanners() {
        final BannerManager manager = manager(provider(messages(3)));
        manager.refresh();
        assertEquals(rowIds(manager), List.of("m1", "m2", "m3"));
        assertEquals(manager.getBannerHeight(), 48);
    }

    @Test
    public void fiveMessagesShowThreeBanners() {
        final BannerManager manager = manager(provider(messages(5)));
        manager.refresh();
        assertEquals(manager.getPanel().getComponentCount(), 3);
        assertEquals(manager.getBannerHeight(), 48);
    }

    @Test
    public void messagesFromSeveralProvidersAreCombinedInProviderOrder() {
        final BannerManager manager = manager(
                provider(List.of(message("first", false))),
                provider(List.of(message("second", false), message("third", false), message("fourth", false))));
        manager.refresh();
        assertEquals(rowIds(manager), List.of("first", "second", "third"));
    }

    @Test
    public void failingProviderDoesNotStopOthers() {
        final BannerProvider failing = () -> {
            throw new IllegalStateException("broken provider");
        };
        final BannerManager manager = manager(failing, provider(List.of(message("ok", false))));
        manager.refresh();
        assertEquals(rowIds(manager), List.of("ok"));
    }

    @Test
    public void nullFromProviderIsIgnored() {
        final BannerManager manager = manager(() -> null, provider(List.of(message("ok", false))));
        manager.refresh();
        assertEquals(rowIds(manager), List.of("ok"));
    }

    @Test
    public void refreshReflectsProviderChanges() {
        final List<BannerMessage> current = new ArrayList<>(messages(3));
        final BannerManager manager = manager(() -> List.copyOf(current));
        manager.refresh();
        assertEquals(manager.getBannerHeight(), 48);

        current.clear();
        current.add(message("only", false));
        manager.refresh();
        assertEquals(rowIds(manager), List.of("only"));
        assertEquals(manager.getBannerHeight(), 16);

        current.clear();
        manager.refresh();
        assertEquals(manager.getBannerHeight(), 0);
    }

    @Test
    public void htmlIsNotRendered() {
        final BannerManager manager = manager(provider(List.of(
                new BannerMessage("h", "<html><img src='http://example.com/x.png'>", null, null, false, null))));
        manager.refresh();
        final JPanel row = (JPanel) manager.getPanel().getComponent(0);
        final JLabel label = (JLabel) ((BorderLayout) row.getLayout()).getLayoutComponent(BorderLayout.CENTER);
        assertEquals(label.getClientProperty("html.disable"), Boolean.TRUE);
        assertNull(label.getClientProperty("html"), "the text must not be rendered as HTML");
        assertNull(label.getToolTipText(), "HTML text must not be used as a tooltip");
    }

    // ---- dismissing ----

    @Test
    public void nonImportantBannerHasDismissButton() {
        final BannerManager manager = manager(provider(List.of(message("a", false))));
        manager.refresh();
        assertNotNull(findDismiss((Container) manager.getPanel().getComponent(0)));
    }

    @Test
    public void importantBannerHasNoDismissButton() {
        final BannerManager manager = manager(provider(List.of(message("a", true))));
        manager.refresh();
        assertNull(findDismiss((Container) manager.getPanel().getComponent(0)));
    }

    @Test
    public void dismissHidesBannerAndIsRemembered() {
        final BannerProvider provider = provider(messages(3));
        final BannerManager manager = manager(provider);
        manager.refresh();

        manager.dismiss("m2");
        assertEquals(rowIds(manager), List.of("m1", "m3"));
        assertEquals(manager.getBannerHeight(), 32);

        // a new session with the same preferences still hides it
        final BannerManager later = manager(provider);
        later.refresh();
        assertEquals(rowIds(later), List.of("m1", "m3"));
    }

    @Test
    public void dismissAllHidesBanner() {
        final BannerManager manager = manager(provider(messages(2)));
        manager.refresh();
        manager.dismiss("m1");
        manager.dismiss("m2");
        assertFalse(manager.getPanel().isVisible());
        assertEquals(manager.getBannerHeight(), 0);
    }

    @Test
    public void dismissImportantHasNoEffect() {
        final BannerManager manager = manager(provider(List.of(message("critical", true))));
        manager.refresh();
        manager.dismiss("critical");
        assertEquals(rowIds(manager), List.of("critical"));
    }

    @Test
    public void dismissalsAreCapped() {
        final BannerManager manager = manager();
        for (int i = 0; i < BannerManager.MAX_REMEMBERED_DISMISSALS + 20; i++) {
            manager.dismiss("id" + i);
        }
        final Set<String> dismissed = manager.getDismissedIds();
        assertEquals(dismissed.size(), BannerManager.MAX_REMEMBERED_DISMISSALS);
        assertFalse(dismissed.contains("id0"), "oldest dismissals are forgotten first");
        assertTrue(dismissed.contains("id" + (BannerManager.MAX_REMEMBERED_DISMISSALS + 19)));
    }

    @Test
    public void noDismissalsByDefault() {
        assertEquals(manager().getDismissedIds(), Collections.emptySet());
    }

    // ---- placement in the main window ----

    @Test
    public void bannerSitsBelowMenuBarAboveContent() throws Exception {
        if (GraphicsEnvironment.isHeadless()) {
            throw new SkipException("Needs a display to create a frame");
        }
        final List<BannerMessage> current = new ArrayList<>(messages(3));
        final BannerManager manager = manager(() -> List.copyOf(current));
        final JFrame[] frameHolder = new JFrame[1];
        runOnEdt(() -> {
            final JFrame frame = new JFrame();
            final JMenuBar menuBar = new JMenuBar();
            menuBar.add(new JMenu("File"));
            frame.setJMenuBar(menuBar);
            frame.setSize(600, 300);
            frameHolder[0] = frame;
            assertTrue(manager.installOn(frame));
            // make the frame displayable (without showing it) so it can be laid out
            frame.pack();
            frame.setSize(600, 300);
            frame.validate();
            assertTrue(frame.getRootPane().getWidth() > 0 && frame.getRootPane().getHeight() > 0, "frame should be laid out");

            final int menuHeight = menuBar.getHeight();
            assertEquals(menuBar.getY(), 0, "menu bar is left where it was");
            assertEquals(manager.getPanel().getY(), menuHeight, "banner sits directly below the menu bar");
            assertEquals(manager.getPanel().getHeight(), 48);
            assertEquals(manager.getPanel().getWidth(), frame.getRootPane().getWidth());
            assertEquals(frame.getContentPane().getY(), menuHeight + 48, "content starts below the banner");
            assertEquals(frame.getContentPane().getY() + frame.getContentPane().getHeight(), frame.getRootPane().getHeight());

            // turning announcements off gives the space back to the content
            current.clear();
            manager.refresh();
            frame.validate();
            assertEquals(frame.getContentPane().getY(), menuHeight);
            assertEquals(frame.getContentPane().getY() + frame.getContentPane().getHeight(), frame.getRootPane().getHeight());
        });
        runOnEdt(() -> frameHolder[0].dispose());
    }

    /**
     * Run on the Event Dispatch Thread, rethrowing any assertion failure so the real cause is reported.
     */
    private static void runOnEdt(final Runnable runnable) throws Exception {
        try {
            SwingUtilities.invokeAndWait(runnable);
        } catch (final InvocationTargetException ex) {
            if (ex.getCause() instanceof Error error) {
                throw error;
            }
            throw ex;
        }
    }

    @Test
    public void installOnNullFrameDoesNothing() {
        assertFalse(manager().installOn(null));
        assertNull(BannerManager.install(null));
    }
}
