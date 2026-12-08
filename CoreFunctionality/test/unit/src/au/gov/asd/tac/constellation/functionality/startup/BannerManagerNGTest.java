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
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.font.TextAttribute;
import java.lang.reflect.InvocationTargetException;
import java.net.URI;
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
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotEquals;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertSame;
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

    private static BannerMessage message(final String id, final int priority) {
        return new BannerMessage(id, "Message " + id, null, null, priority);
    }

    private static List<BannerMessage> messages(final int count) {
        final List<BannerMessage> result = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            result.add(message("m" + i, BannerMessage.DEFAULT_PRIORITY));
        }
        return result;
    }

    private static List<String> ids(final List<BannerMessage> messages) {
        return messages.stream().map(BannerMessage::getId).toList();
    }

    private static BannerProvider provider(final List<BannerMessage> messages) {
        return () -> messages;
    }

    private BannerManager manager(final BannerProvider... providers) {
        return new BannerManager(List.of(providers), prefs, BannerManager.BASE_SYSTEM_FONT_SIZE);
    }

    private BannerManager managerWithFontSize(final int systemFontSize, final BannerProvider... providers) {
        return new BannerManager(List.of(providers), prefs, systemFontSize);
    }

    private static List<String> rowIds(final Container rows) {
        final List<String> ids = new ArrayList<>();
        for (final Component row : rows.getComponents()) {
            ids.add(row.getName().substring(BannerManager.ROW_NAME_PREFIX.length()));
        }
        return ids;
    }

    private static List<String> rowIds(final BannerManager manager) {
        return rowIds(manager.getPanel());
    }

    /**
     * Find a named component anywhere inside a container.
     */
    private static Component find(final Container container, final String name) {
        for (final Component c : container.getComponents()) {
            if (name.equals(c.getName())) {
                return c;
            }
            if (c instanceof Container inner) {
                final Component found = find(inner, name);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static List<String> labelTexts(final Container container) {
        final List<String> texts = new ArrayList<>();
        for (final Component c : container.getComponents()) {
            if (c instanceof JLabel label) {
                if (label.getText() != null && !label.getText().isEmpty()) {
                    texts.add(label.getText());
                }
            } else if (c instanceof Container inner) {
                texts.addAll(labelTexts(inner));
            }
        }
        return texts;
    }

    private static Container row(final BannerManager manager, final int index) {
        return (Container) manager.getPanel().getComponent(index);
    }

    // ---- font size and row height ----

    @Test
    public void defaultFontSizeAndRowHeight() {
        assertEquals(BannerManager.getBannerFontSize(12), 12);
        assertEquals(BannerManager.getRowHeight(12), 16);
        final BannerManager manager = manager();
        assertEquals(manager.getFontSize(), 12);
        assertEquals(manager.getRowHeight(), 16);
    }

    @Test
    public void fontSize16GivesBannerFont14AndRows18() {
        assertEquals(BannerManager.getBannerFontSize(16), 14);
        assertEquals(BannerManager.getRowHeight(14), 18);
        final BannerManager manager = managerWithFontSize(16);
        assertEquals(manager.getFontSize(), 14);
        assertEquals(manager.getRowHeight(), 18);
    }

    @Test
    public void bannerFontGrowsOnePointForEveryTwoPoints() {
        assertEquals(BannerManager.getBannerFontSize(13), 12);
        assertEquals(BannerManager.getBannerFontSize(14), 13);
        assertEquals(BannerManager.getBannerFontSize(15), 13);
        assertEquals(BannerManager.getBannerFontSize(18), 15);
        assertEquals(BannerManager.getBannerFontSize(20), 16);
        assertEquals(BannerManager.getBannerFontSize(24), 18);
    }

    @Test
    public void bannerFontShrinksForSmallerFontSizes() {
        assertEquals(BannerManager.getBannerFontSize(11), 12);
        assertEquals(BannerManager.getBannerFontSize(10), 11);
        assertEquals(BannerManager.getBannerFontSize(8), 10);
        assertTrue(BannerManager.getBannerFontSize(-100) >= 1);
    }

    @Test
    public void systemFontSizeComesFromFontsizeOption() {
        final Object original = UIManager.get("customFontSize");
        try {
            UIManager.put("customFontSize", null);
            assertEquals(BannerManager.getSystemFontSize(), BannerManager.BASE_SYSTEM_FONT_SIZE);
            UIManager.put("customFontSize", 16);
            assertEquals(BannerManager.getSystemFontSize(), 16);
            assertEquals(new BannerManager(List.of(), prefs).getRowHeight(), 18, "the --fontsize option is used by default");
            UIManager.put("customFontSize", "not a number");
            assertEquals(BannerManager.getSystemFontSize(), BannerManager.BASE_SYSTEM_FONT_SIZE);
        } finally {
            UIManager.put("customFontSize", original);
        }
    }

    @Test
    public void rowsAndTextUseScaledSizes() {
        final BannerManager manager = managerWithFontSize(16, provider(List.of(new BannerMessage("l", "Issue found, see details", null, null, 5,
                URI.create("https://example.com/issue"), "details"), message("b", 5), message("c", 5), message("d", 5))));
        manager.refresh();
        assertEquals(manager.getBannerHeight(), 54, "three rows of 18px");
        for (int i = 0; i < 3; i++) {
            assertEquals(row(manager, i).getPreferredSize().height, 18);
        }
        for (final String name : List.of(BannerManager.LINK_NAME, BannerManager.DISMISS_NAME)) {
            assertEquals(find(row(manager, 0), name).getFont().getSize(), 14, name);
        }
        assertEquals(find(row(manager, 2), BannerManager.MORE_NAME).getFont().getSize(), 14);
        for (final Component c : ((Container) row(manager, 1).getComponent(0)).getComponents()) {
            assertEquals(c.getFont().getSize(), 14, "message text");
        }
    }

    // ---- choosing and ordering ----

    @Test
    public void selectNoMessages() {
        assertTrue(BannerManager.select(List.of(), Set.of()).isEmpty());
    }

    @Test
    public void selectSortsByPriorityOneFirst() {
        final List<BannerMessage> all = List.of(message("p5", 5), message("p1", 1), message("p3", 3), message("p2", 2));
        assertEquals(ids(BannerManager.select(all, Set.of())), List.of("p1", "p2", "p3", "p5"));
    }

    @Test
    public void selectKeepsProviderOrderForEqualPriority() {
        final List<BannerMessage> all = List.of(message("admin", 2), message("general-a", 2), message("first", 1), message("general-b", 2));
        assertEquals(ids(BannerManager.select(all, Set.of())), List.of("first", "admin", "general-a", "general-b"));
    }

    @Test
    public void selectKeepsEverythingForTheOverflow() {
        assertEquals(BannerManager.select(messages(5), Set.of()).size(), 5);
    }

    @Test
    public void selectHidesDismissed() {
        assertEquals(ids(BannerManager.select(messages(3), Set.of("m2"))), List.of("m1", "m3"));
    }

    @Test
    public void selectNeverHidesPriorityOne() {
        assertEquals(ids(BannerManager.select(List.of(message("critical", 1)), Set.of("critical"))), List.of("critical"));
    }

    @Test
    public void selectDropsDuplicateIds() {
        final List<BannerMessage> all = List.of(message("a", 5), message("a", 5), message("b", 5));
        assertEquals(ids(BannerManager.select(all, Set.of())), List.of("a", "b"));
    }

    // ---- number of rows ----

    @Test
    public void noMessagesTakesNoSpace() {
        final BannerManager manager = manager(provider(List.of()));
        manager.refresh();
        assertFalse(manager.getPanel().isVisible());
        assertEquals(manager.getBannerHeight(), 0);
        assertTrue(manager.getOverflow().isEmpty());
    }

    @Test
    public void noProvidersTakesNoSpace() {
        final BannerManager manager = manager();
        manager.refresh();
        assertEquals(manager.getBannerHeight(), 0);
    }

    @Test
    public void oneBanner() {
        final BannerManager manager = manager(provider(List.of(new BannerMessage("x", "Merry Christmas!", Color.GREEN, Color.WHITE, 5))));
        manager.refresh();

        assertTrue(manager.getPanel().isVisible());
        assertEquals(rowIds(manager), List.of("x"));
        assertEquals(manager.getBannerHeight(), 16);
        assertEquals(row(manager, 0).getBackground(), Color.GREEN);
        assertEquals(labelTexts(row(manager, 0)).get(0), "Merry Christmas!");
        assertNull(find(manager.getPanel(), BannerManager.MORE_NAME), "no ellipsis with one message");
    }

    @Test
    public void threeBannersInPriorityOrder() {
        final BannerManager manager = manager(provider(List.of(message("low", 5), message("high", 1), message("mid", 3))));
        manager.refresh();
        assertEquals(rowIds(manager), List.of("high", "mid", "low"));
        assertEquals(manager.getBannerHeight(), 48);
        assertNull(find(manager.getPanel(), BannerManager.MORE_NAME), "no ellipsis with exactly three messages");
        assertTrue(manager.getOverflow().isEmpty());
    }

    @Test
    public void moreThanThreeShowsEllipsisOnThirdRow() {
        final BannerManager manager = manager(provider(messages(5)));
        manager.refresh();
        assertEquals(rowIds(manager), List.of("m1", "m2", "m3"));
        assertEquals(manager.getBannerHeight(), 48);
        assertEquals(ids(manager.getOverflow()), List.of("m4", "m5"));

        assertNull(find(row(manager, 0), BannerManager.MORE_NAME));
        assertNull(find(row(manager, 1), BannerManager.MORE_NAME));
        final JLabel more = (JLabel) find(row(manager, 2), BannerManager.MORE_NAME);
        assertNotNull(more, "the third row should have an ellipsis");
        assertEquals(more.getText(), BannerManager.ELLIPSIS);
        assertEquals(more.getToolTipText(), "2 more announcements");
    }

    @Test
    public void ellipsisComesBeforeDismissButton() {
        final BannerManager manager = manager(provider(messages(4)));
        manager.refresh();
        final Container third = row(manager, 2);
        final Component more = find(third, BannerManager.MORE_NAME);
        final Component dismiss = find(third, BannerManager.DISMISS_NAME);
        assertNotNull(more);
        assertNotNull(dismiss);
        assertSame(more.getParent(), dismiss.getParent());
        final List<Component> buttons = List.of(more.getParent().getComponents());
        assertTrue(buttons.indexOf(more) < buttons.indexOf(dismiss), "ellipsis should be before the dismiss button");
        assertEquals(((JLabel) more).getToolTipText(), "1 more announcement");
    }

    @Test
    public void ellipsisOnPriorityOneThirdRowHasNoDismiss() {
        final BannerManager manager = manager(provider(List.of(message("a", 1), message("b", 1), message("c", 1), message("d", 5))));
        manager.refresh();
        assertNotNull(find(row(manager, 2), BannerManager.MORE_NAME));
        assertNull(find(row(manager, 2), BannerManager.DISMISS_NAME));
    }

    @Test
    public void messagesFromSeveralProvidersAreCombined() {
        final BannerManager manager = manager(
                provider(List.of(message("admin", 5))),
                provider(List.of(message("general-critical", 1), message("general", 5))));
        manager.refresh();
        assertEquals(rowIds(manager), List.of("general-critical", "admin", "general"));
    }

    @Test
    public void failingProviderDoesNotStopOthers() {
        final BannerProvider failing = () -> {
            throw new IllegalStateException("broken provider");
        };
        final BannerManager manager = manager(failing, provider(List.of(message("ok", 5))));
        manager.refresh();
        assertEquals(rowIds(manager), List.of("ok"));
    }

    @Test
    public void nullFromProviderIsIgnored() {
        final BannerManager manager = manager(() -> null, provider(List.of(message("ok", 5))));
        manager.refresh();
        assertEquals(rowIds(manager), List.of("ok"));
    }

    @Test
    public void refreshReflectsProviderChanges() {
        final List<BannerMessage> current = new ArrayList<>(messages(5));
        final BannerManager manager = manager(() -> List.copyOf(current));
        manager.refresh();
        assertEquals(manager.getBannerHeight(), 48);
        assertEquals(manager.getOverflow().size(), 2);

        current.clear();
        current.add(message("only", 5));
        manager.refresh();
        assertEquals(rowIds(manager), List.of("only"));
        assertEquals(manager.getBannerHeight(), 16);
        assertTrue(manager.getOverflow().isEmpty());

        current.clear();
        manager.refresh();
        assertEquals(manager.getBannerHeight(), 0);
    }

    // ---- links ----

    @Test
    public void onlyTheLinkTextIsALink() {
        final BannerManager manager = manager(provider(List.of(new BannerMessage("l", "Issue found, see details here", null, null, 5,
                URI.create("https://example.com/issue"), "details"))));
        manager.refresh();
        final Container row = row(manager, 0);
        assertEquals(labelTexts(row).subList(0, 3), List.of("Issue found, see ", "details", " here"));

        final JLabel link = (JLabel) find(row, BannerManager.LINK_NAME);
        assertNotNull(link);
        assertEquals(link.getText(), "details");
        assertEquals(link.getFont().getAttributes().get(TextAttribute.UNDERLINE), TextAttribute.UNDERLINE_ON, "the link should be underlined");
        assertEquals(link.getToolTipText(), "https://example.com/issue");
        assertTrue(link.getMouseListeners().length > 0, "the link should be clickable");

        for (final Component c : link.getParent().getComponents()) {
            if (c != link && c instanceof JLabel other) {
                assertNotEquals(other.getFont().getAttributes().get(TextAttribute.UNDERLINE), TextAttribute.UNDERLINE_ON,
                        "only the link text is underlined");
                assertEquals(other.getMouseListeners().length, 0, "only the link text is clickable");
            }
        }
    }

    @Test
    public void linkWithoutLinkTextShowsClickHere() {
        final BannerManager manager = manager(provider(List.of(new BannerMessage("l", "Issue found", null, null, 5,
                URI.create("https://example.com/issue"), null))));
        manager.refresh();
        final JLabel link = (JLabel) find(row(manager, 0), BannerManager.LINK_NAME);
        assertEquals(link.getText(), BannerMessage.DEFAULT_LINK_TEXT);
        assertEquals(labelTexts(row(manager, 0)).get(0), "Issue found ");
    }

    @Test
    public void noLinkMeansNoLinkLabel() {
        final BannerManager manager = manager(provider(List.of(message("a", 5))));
        manager.refresh();
        assertNull(find(row(manager, 0), BannerManager.LINK_NAME));
    }

    @Test
    public void htmlIsNotRendered() {
        final BannerManager manager = manager(provider(List.of(
                new BannerMessage("h", "<html><img src='http://example.com/x.png'>", null, null, 5))));
        manager.refresh();
        for (final Component c : ((Container) row(manager, 0).getComponent(0)).getComponents()) {
            final JLabel label = (JLabel) c;
            assertEquals(label.getClientProperty("html.disable"), Boolean.TRUE);
            assertNull(label.getClientProperty("html"), "the text must not be rendered as HTML");
        }
    }

    // ---- dismissing ----

    @Test
    public void priorityOneHasNoDismissButton() {
        final BannerManager manager = manager(provider(List.of(message("a", 1))));
        manager.refresh();
        assertNull(find(row(manager, 0), BannerManager.DISMISS_NAME));
    }

    @Test
    public void otherPrioritiesHaveDismissButton() {
        final BannerManager manager = manager(provider(List.of(message("p2", 2), message("p5", 5))));
        manager.refresh();
        assertNotNull(find(row(manager, 0), BannerManager.DISMISS_NAME));
        assertNotNull(find(row(manager, 1), BannerManager.DISMISS_NAME));
    }

    @Test
    public void dismissHidesBannerAndIsRemembered() {
        final BannerProvider provider = provider(messages(3));
        final BannerManager manager = manager(provider);
        manager.refresh();

        manager.dismiss("m2");
        assertEquals(rowIds(manager), List.of("m1", "m3"));
        assertEquals(manager.getBannerHeight(), 32);

        final BannerManager later = manager(provider);
        later.refresh();
        assertEquals(rowIds(later), List.of("m1", "m3"));
    }

    @Test
    public void dismissMovesOverflowUp() {
        final BannerManager manager = manager(provider(messages(5)));
        manager.refresh();
        manager.dismiss("m1");
        assertEquals(rowIds(manager), List.of("m2", "m3", "m4"));
        assertEquals(ids(manager.getOverflow()), List.of("m5"));
        manager.dismiss("m2");
        assertEquals(rowIds(manager), List.of("m3", "m4", "m5"));
        assertTrue(manager.getOverflow().isEmpty());
        assertNull(find(manager.getPanel(), BannerManager.MORE_NAME), "ellipsis goes once everything fits");
    }

    @Test
    public void dismissAllLeavesOnlyPriorityOne() {
        final BannerManager manager = manager(provider(List.of(message("critical", 1), message("a", 3), message("b", 5))));
        manager.refresh();
        manager.dismiss("a");
        manager.dismiss("b");
        manager.dismiss("critical");
        assertEquals(rowIds(manager), List.of("critical"));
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

    @Test
    public void installOnNullFrameDoesNothing() {
        assertFalse(manager().installOn(null));
        assertNull(BannerManager.install(null));
    }

    // ---- window tests (need a display) ----

    private static void requireDisplay() {
        if (GraphicsEnvironment.isHeadless()) {
            throw new SkipException("Needs a display");
        }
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

    private static JFrame createFrame(final BannerManager manager) {
        final JFrame frame = new JFrame();
        final JMenuBar menuBar = new JMenuBar();
        menuBar.add(new JMenu("File"));
        frame.setJMenuBar(menuBar);
        assertTrue(manager.installOn(frame));
        // make the frame displayable (without showing it) so it can be laid out
        frame.pack();
        frame.setSize(600, 300);
        frame.validate();
        return frame;
    }

    private static void close(final BannerManager manager, final JFrame frame) {
        if (manager.getOverflowWindow() != null) {
            manager.getOverflowWindow().dispose();
        }
        frame.dispose();
    }

    @Test
    public void bannerSitsBelowMenuBarAboveContent() throws Exception {
        checkLayout(BannerManager.BASE_SYSTEM_FONT_SIZE, 16);
    }

    @Test
    public void bannerLayoutWithLargerFontSize() throws Exception {
        checkLayout(16, 18);
    }

    private void checkLayout(final int systemFontSize, final int rowHeight) throws Exception {
        requireDisplay();
        final List<BannerMessage> current = new ArrayList<>(messages(3));
        final BannerManager manager = managerWithFontSize(systemFontSize, () -> List.copyOf(current));
        runOnEdt(() -> {
            final JFrame frame = createFrame(manager);
            try {
                assertTrue(frame.getRootPane().getWidth() > 0 && frame.getRootPane().getHeight() > 0, "frame should be laid out");
                final int menuHeight = frame.getJMenuBar().getHeight();
                assertEquals(frame.getJMenuBar().getY(), 0, "menu bar is left where it was");
                assertEquals(manager.getPanel().getY(), menuHeight, "banner sits directly below the menu bar");
                assertEquals(manager.getPanel().getHeight(), 3 * rowHeight, "three rows");
                assertEquals(manager.getPanel().getWidth(), frame.getRootPane().getWidth(), "banner is the full width");
                assertEquals(frame.getContentPane().getY(), menuHeight + 3 * rowHeight, "content starts below the banner");
                assertEquals(frame.getContentPane().getY() + frame.getContentPane().getHeight(), frame.getRootPane().getHeight());

                // rows are stacked one under the other
                for (int i = 0; i < 3; i++) {
                    assertEquals(manager.getPanel().getComponent(i).getY(), i * rowHeight);
                    assertEquals(manager.getPanel().getComponent(i).getHeight(), rowHeight);
                }

                current.clear();
                manager.refresh();
                frame.validate();
                assertEquals(frame.getContentPane().getY(), menuHeight, "content moves back up when there is no banner");
            } finally {
                close(manager, frame);
            }
        });
    }

    @Test
    public void ellipsisOpensWindowWithRemainingBanners() throws Exception {
        requireDisplay();
        final BannerManager manager = manager(provider(List.of(
                message("a", 1), message("b", 2), message("c", 3), message("d", 1), message("e", 4), message("f", 5))));
        runOnEdt(() -> {
            final JFrame frame = createFrame(manager);
            try {
                // priority order: a, d (1), b (2), then c, e, f go to the window
                assertEquals(rowIds(manager), List.of("a", "d", "b"));
                assertEquals(ids(manager.getOverflow()), List.of("c", "e", "f"));
                assertNull(manager.getOverflowWindow());

                manager.showOverflowWindow();
                assertNotNull(manager.getOverflowWindow());
                assertEquals(manager.getOverflowWindow().getTitle(), BannerManager.OVERFLOW_TITLE);
                final Container windowRows = find(manager.getOverflowWindow().getContentPane(), BannerManager.ROW_NAME_PREFIX + "c").getParent();
                assertEquals(rowIds(windowRows), List.of("c", "e", "f"));
                assertNotNull(find(windowRows, BannerManager.DISMISS_NAME), "remaining banners can be dismissed from the window");
                assertNull(find(windowRows, BannerManager.MORE_NAME), "no ellipsis inside the window");

                // dismissing from the window updates it
                manager.dismiss("e");
                final Container updated = find(manager.getOverflowWindow().getContentPane(), BannerManager.ROW_NAME_PREFIX + "c").getParent();
                assertEquals(rowIds(updated), List.of("c", "f"));

                // dismissing a banner row moves the next one up out of the window
                manager.dismiss("b");
                assertEquals(rowIds(manager), List.of("a", "d", "c"));
                assertEquals(ids(manager.getOverflow()), List.of("f"));

                // once nothing is left over, the window closes
                manager.dismiss("f");
                assertTrue(manager.getOverflow().isEmpty());
                assertNull(manager.getOverflowWindow(), "the window closes when there is nothing left to show");
            } finally {
                close(manager, frame);
            }
        });
    }

    @Test
    public void priorityOneInWindowCannotBeDismissed() throws Exception {
        requireDisplay();
        final BannerManager manager = manager(provider(List.of(message("a", 1), message("b", 1), message("c", 1), message("d", 1))));
        runOnEdt(() -> {
            final JFrame frame = createFrame(manager);
            try {
                manager.showOverflowWindow();
                final Container row = (Container) find(manager.getOverflowWindow().getContentPane(), BannerManager.ROW_NAME_PREFIX + "d");
                assertNotNull(row);
                assertNull(find(row, BannerManager.DISMISS_NAME));
            } finally {
                close(manager, frame);
            }
        });
    }

    @Test
    public void windowDoesNotOpenWithoutOverflow() throws Exception {
        requireDisplay();
        final BannerManager manager = manager(provider(messages(3)));
        runOnEdt(() -> {
            final JFrame frame = createFrame(manager);
            try {
                manager.showOverflowWindow();
                assertNull(manager.getOverflowWindow());
            } finally {
                close(manager, frame);
            }
        });
    }
}
