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
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.LayoutManager;
import java.awt.LayoutManager2;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.font.TextAttribute;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.prefs.Preferences;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.plaf.basic.BasicHTML;
import org.openide.util.Lookup;
import org.openide.util.NbPreferences;

/**
 * Shows banner messages from every registered {@link BannerProvider} as rows across the top of the main window,
 * directly below the title bar and menu bar and above the toolbars and application content.
 * <p>
 * The banner text is {@value #BASE_FONT_SIZE}pt and each row is {@value #ROW_PADDING}px taller than the text (16px).
 * When the application is run with a larger font size (e.g. {@code --fontsize 16}), the banner text grows by 1pt for
 * every 2pt of increase (so 14pt text in 18px rows for {@code --fontsize 16}).
 * <p>
 * Messages are shown in priority order (1 first). Up to {@value #MAX_ROWS} rows are shown; when there are more
 * messages, the last row ends with an ellipsis that opens a window listing the rest. Messages other than priority 1
 * have a dismiss button, and dismissals are remembered between sessions. When there are no messages, the banner takes
 * up no space.
 *
 * @author daceiankelly
 */
public final class BannerManager {

    private static final Logger LOGGER = Logger.getLogger(BannerManager.class.getName());

    /**
     * The system font size the banner sizes are based on, used when no {@code --fontsize} is given.
     */
    public static final int BASE_SYSTEM_FONT_SIZE = 12;
    /**
     * The banner font size at the base system font size.
     */
    public static final int BASE_FONT_SIZE = 12;
    /**
     * How much taller each row is than the banner font size.
     */
    public static final int ROW_PADDING = 4;
    public static final int MAX_ROWS = 3;

    static final String DISMISSED_KEY = "bannerDismissedIds";
    static final int MAX_REMEMBERED_DISMISSALS = 100;
    static final String ROW_NAME_PREFIX = "bannerRow:";
    static final String DISMISS_NAME = "bannerDismiss";
    static final String MORE_NAME = "bannerMore";
    static final String LINK_NAME = "bannerLink";
    static final String ELLIPSIS = "…";
    static final String OVERFLOW_TITLE = "More Announcements";

    private final List<? extends BannerProvider> providers;
    private final Preferences prefs;
    private final JPanel panel;
    private final int fontSize;
    private final int rowHeight;
    private List<BannerMessage> overflow = List.of();
    private JDialog overflowWindow = null;

    BannerManager(final Collection<? extends BannerProvider> providers, final Preferences prefs) {
        this(providers, prefs, getSystemFontSize());
    }

    BannerManager(final Collection<? extends BannerProvider> providers, final Preferences prefs, final int systemFontSize) {
        this.providers = List.copyOf(providers);
        this.prefs = prefs;
        this.fontSize = getBannerFontSize(systemFontSize);
        this.rowHeight = getRowHeight(fontSize);
        this.panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);
        panel.setVisible(false);
    }

    /**
     * Install the banner on the main window using the providers registered in the default {@link Lookup}. Must be
     * called on the Event Dispatch Thread.
     *
     * @param frame The main application frame.
     * @return The installed manager, or null if the frame has no root pane.
     */
    public static BannerManager install(final JFrame frame) {
        if (frame == null || frame.getRootPane() == null) {
            return null;
        }
        final BannerManager manager = new BannerManager(Lookup.getDefault().lookupAll(BannerProvider.class),
                NbPreferences.forModule(BannerManager.class));
        return manager.installOn(frame) ? manager : null;
    }

    boolean installOn(final JFrame frame) {
        if (frame == null || frame.getRootPane() == null) {
            return false;
        }
        final JRootPane rootPane = frame.getRootPane();
        rootPane.getLayeredPane().add(panel, JLayeredPane.FRAME_CONTENT_LAYER);
        applyLayout(rootPane);

        // A Look and Feel change can install a new root pane layout, so re-wrap it if that happens
        rootPane.addPropertyChangeListener("UI", evt -> applyLayout(rootPane));

        for (final BannerProvider provider : providers) {
            provider.addChangeListener(evt -> SwingUtilities.invokeLater(this::refresh));
        }
        refresh();
        return true;
    }

    private void applyLayout(final JRootPane rootPane) {
        final LayoutManager current = rootPane.getLayout();
        if (!(current instanceof BannerRootLayout)) {
            rootPane.setLayout(new BannerRootLayout(current, rootPane, panel));
        }
    }

    /**
     * The font size the application was started with: the {@code --fontsize} option if given, otherwise
     * {@value #BASE_SYSTEM_FONT_SIZE}.
     *
     * @return The system font size.
     */
    static int getSystemFontSize() {
        // NetBeans stores the --fontsize option here
        return UIManager.get("customFontSize") instanceof Integer size && size > 0 ? size : BASE_SYSTEM_FONT_SIZE;
    }

    /**
     * The banner font size for a system font size: {@value #BASE_FONT_SIZE}, plus 1 for every 2 the system font size is
     * above {@value #BASE_SYSTEM_FONT_SIZE} (or minus 1 for every 2 below it).
     *
     * @param systemFontSize The system font size.
     * @return The banner font size.
     */
    static int getBannerFontSize(final int systemFontSize) {
        return Math.max(1, BASE_FONT_SIZE + (systemFontSize - BASE_SYSTEM_FONT_SIZE) / 2);
    }

    /**
     * The height of a banner row for a banner font size: {@value #ROW_PADDING} more than the font size.
     *
     * @param bannerFontSize The banner font size.
     * @return The row height.
     */
    static int getRowHeight(final int bannerFontSize) {
        return bannerFontSize + ROW_PADDING;
    }

    /**
     * @return The font size of the banner text.
     */
    int getFontSize() {
        return fontSize;
    }

    /**
     * @return The height of each banner row.
     */
    int getRowHeight() {
        return rowHeight;
    }

    /**
     * @return The panel holding the banner rows.
     */
    JPanel getPanel() {
        return panel;
    }

    /**
     * @return The messages not shown in the banner, listed in the overflow window.
     */
    List<BannerMessage> getOverflow() {
        return overflow;
    }

    /**
     * @return The overflow window if it is open, otherwise null.
     */
    JDialog getOverflowWindow() {
        return overflowWindow;
    }

    /**
     * @return The height the banner currently takes up.
     */
    int getBannerHeight() {
        return panel.isVisible() ? panel.getComponentCount() * rowHeight : 0;
    }

    /**
     * Rebuild the banner rows (and the overflow window, if open) from the providers' current messages. Must be called
     * on the Event Dispatch Thread.
     */
    void refresh() {
        final List<BannerMessage> all = new ArrayList<>();
        for (final BannerProvider provider : providers) {
            try {
                final List<BannerMessage> messages = provider.getMessages();
                if (messages != null) {
                    all.addAll(messages);
                }
            } catch (final RuntimeException ex) {
                LOGGER.log(Level.WARNING, "Banner provider " + provider.getClass().getName() + " failed", ex);
            }
        }

        final List<BannerMessage> sorted = select(all, getDismissedIds());
        final List<BannerMessage> shown = sorted.subList(0, Math.min(MAX_ROWS, sorted.size()));
        overflow = List.copyOf(sorted.subList(shown.size(), sorted.size()));

        panel.removeAll();
        for (int i = 0; i < shown.size(); i++) {
            final boolean last = i == shown.size() - 1;
            panel.add(createRow(shown.get(i), last && !overflow.isEmpty()));
        }
        panel.setVisible(!shown.isEmpty());
        updateOverflowWindow();

        final JRootPane rootPane = SwingUtilities.getRootPane(panel);
        if (rootPane != null) {
            rootPane.revalidate();
            rootPane.repaint();
        }
    }

    /**
     * Choose the messages to show: drop dismissed messages (other than priority 1) and duplicate ids, then sort by
     * priority, keeping the given order for messages with the same priority.
     *
     * @param messages All messages, in provider order.
     * @param dismissed The ids of messages the user has dismissed.
     * @return The messages to show, in display order. The first {@value #MAX_ROWS} are shown in the banner.
     */
    static List<BannerMessage> select(final List<BannerMessage> messages, final Set<String> dismissed) {
        final Map<String, BannerMessage> unique = new LinkedHashMap<>();
        for (final BannerMessage message : messages) {
            if (message != null && (!message.isDismissible() || !dismissed.contains(message.getId()))) {
                unique.putIfAbsent(message.getId(), message);
            }
        }
        return unique.values().stream()
                .sorted(Comparator.comparingInt(BannerMessage::getPriority)) // stable sort keeps provider order
                .collect(Collectors.toUnmodifiableList());
    }

    /**
     * Dismiss a message so it is no longer shown, now or in later sessions. Priority 1 messages cannot be dismissed.
     *
     * @param id The id of the message.
     */
    void dismiss(final String id) {
        final Set<String> dismissed = getDismissedIds();
        dismissed.remove(id);
        dismissed.add(id);
        // only remember the most recent dismissals so the preference stays small
        final List<String> recent = new ArrayList<>(dismissed);
        final List<String> kept = recent.subList(Math.max(0, recent.size() - MAX_REMEMBERED_DISMISSALS), recent.size());
        prefs.put(DISMISSED_KEY, String.join("\n", kept));
        refresh();
    }

    Set<String> getDismissedIds() {
        final String value = prefs.get(DISMISSED_KEY, "");
        return Arrays.stream(value.split("\n"))
                .filter(id -> !id.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /**
     * Open (or bring to the front) the window listing the messages that do not fit in the banner.
     */
    void showOverflowWindow() {
        if (overflow.isEmpty()) {
            return;
        }
        if (overflowWindow == null) {
            final Window owner = SwingUtilities.getWindowAncestor(panel);
            overflowWindow = new JDialog(owner, OVERFLOW_TITLE);
            overflowWindow.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
            overflowWindow.addWindowListener(new java.awt.event.WindowAdapter() {
                @Override
                public void windowClosed(final java.awt.event.WindowEvent e) {
                    overflowWindow = null;
                }
            });
            updateOverflowWindow();
            overflowWindow.setSize(Math.max(500, owner == null ? 600 : owner.getWidth() / 2),
                    Math.min(400, overflow.size() * rowHeight + 60));
            overflowWindow.setLocationRelativeTo(owner);
        }
        overflowWindow.setVisible(true);
        overflowWindow.toFront();
    }

    private void updateOverflowWindow() {
        if (overflowWindow == null) {
            return;
        }
        if (overflow.isEmpty()) {
            overflowWindow.dispose();
            overflowWindow = null;
            return;
        }
        final JPanel rows = new JPanel();
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        for (final BannerMessage message : overflow) {
            rows.add(createRow(message, false));
        }
        final JPanel holder = new JPanel(new BorderLayout());
        holder.add(rows, BorderLayout.NORTH);
        overflowWindow.setContentPane(new JScrollPane(holder));
        overflowWindow.revalidate();
        overflowWindow.repaint();
    }

    private JPanel createRow(final BannerMessage message, final boolean showMore) {
        final JPanel row = new JPanel(new BorderLayout());
        row.setName(ROW_NAME_PREFIX + message.getId());
        row.setOpaque(true);
        row.setBackground(message.getBackground());
        row.setPreferredSize(new Dimension(0, rowHeight));
        row.setMinimumSize(new Dimension(0, rowHeight));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, rowHeight));

        // the message, with only the link text underlined and clickable
        final JPanel text = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        text.setOpaque(false);
        text.add(createLabel(message.getTextBeforeLink(), message, Font.BOLD, fontSize));
        if (message.getLink() != null) {
            text.add(createLinkLabel(message));
            text.add(createLabel(message.getTextAfterLink(), message, Font.BOLD, fontSize));
        }
        if (!BasicHTML.isHTMLString(message.getText())) {
            text.setToolTipText(message.getLink() == null ? message.getText() : message.getText() + " - " + message.getLink());
        }
        row.add(text, BorderLayout.CENTER);

        // ellipsis (more messages) and dismiss button on the right
        final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        buttons.setOpaque(false);
        if (showMore) {
            final JLabel more = createLabel(ELLIPSIS, message, Font.BOLD, fontSize);
            more.setName(MORE_NAME);
            more.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
            more.setToolTipText(overflow.size() + " more announcement" + (overflow.size() == 1 ? "" : "s"));
            more.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            more.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(final MouseEvent e) {
                    showOverflowWindow();
                }
            });
            buttons.add(more);
        }
        if (message.isDismissible()) {
            final JLabel dismiss = createLabel("×", message, Font.BOLD, fontSize);
            dismiss.setName(DISMISS_NAME);
            dismiss.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
            dismiss.setToolTipText("Dismiss");
            dismiss.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            dismiss.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(final MouseEvent e) {
                    dismiss(message.getId());
                }
            });
            buttons.add(dismiss);
        }
        if (buttons.getComponentCount() > 0) {
            row.add(buttons, BorderLayout.EAST);
            // balance the buttons so the text stays centered across the window
            row.add(Box.createHorizontalStrut(buttons.getPreferredSize().width), BorderLayout.WEST);
        }
        return row;
    }

    private static JLabel createLabel(final String text, final BannerMessage message, final int style, final int size) {
        final JLabel label = new JLabel();
        // announcement text may come from a remote file, so never render it as HTML (must be set before the text)
        label.putClientProperty("html.disable", Boolean.TRUE);
        label.setText(text);
        label.setForeground(message.getForeground());
        label.setFont(label.getFont().deriveFont(style, (float) size));
        return label;
    }

    private JLabel createLinkLabel(final BannerMessage message) {
        final JLabel link = createLabel(message.getLinkText(), message, Font.BOLD, fontSize);
        link.setName(LINK_NAME);
        final Map<TextAttribute, Object> attributes = new LinkedHashMap<>();
        attributes.put(TextAttribute.UNDERLINE, TextAttribute.UNDERLINE_ON);
        link.setFont(link.getFont().deriveFont(attributes));
        link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        link.setToolTipText(message.getLink().toString());
        link.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(final MouseEvent e) {
                openInBrowser(message.getLink());
            }
        });
        return link;
    }

    /**
     * Open a link in the user's default web browser (not inside Constellation).
     *
     * @param link The link to open.
     */
    static void openInBrowser(final URI link) {
        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            LOGGER.log(Level.WARNING, "Unable to open {0}: no default web browser is available", link);
            return;
        }
        // opening the browser can be slow, so keep it off the Event Dispatch Thread
        final Thread thread = new Thread(() -> {
            try {
                Desktop.getDesktop().browse(link);
            } catch (final IOException | RuntimeException ex) {
                LOGGER.log(Level.WARNING, "Unable to open " + link + " in the web browser", ex);
            }
        }, "Banner Link Opener");
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * Wraps the root pane's existing layout, placing the banner where the content pane starts (below the title bar
     * and menu bar) and shifting the content pane down by the banner height. The title bar and menu bar are left
     * untouched so Look and Feels that draw their own title bar (e.g. FlatLaf) keep working window controls.
     */
    private final class BannerRootLayout implements LayoutManager2 {

        private final LayoutManager delegate;
        private final JRootPane rootPane;
        private final JPanel banner;

        BannerRootLayout(final LayoutManager delegate, final JRootPane rootPane, final JPanel banner) {
            this.delegate = delegate;
            this.rootPane = rootPane;
            this.banner = banner;
        }

        @Override
        public void layoutContainer(final Container parent) {
            if (delegate != null) {
                delegate.layoutContainer(parent);
            }
            final Container contentPane = rootPane.getContentPane();
            final int height = getBannerHeight();
            if (contentPane == null || height == 0) {
                banner.setBounds(0, 0, 0, 0);
                return;
            }
            final Rectangle b = contentPane.getBounds();
            banner.setBounds(b.x, b.y, b.width, height);
            banner.validate();
            contentPane.setBounds(b.x, b.y + height, b.width, Math.max(0, b.height - height));
        }

        private Dimension addBanner(final Dimension d) {
            final int height = getBannerHeight();
            return d == null ? new Dimension(0, height) : new Dimension(d.width, d.height + height);
        }

        @Override
        public Dimension preferredLayoutSize(final Container parent) {
            return addBanner(delegate == null ? null : delegate.preferredLayoutSize(parent));
        }

        @Override
        public Dimension minimumLayoutSize(final Container parent) {
            return addBanner(delegate == null ? null : delegate.minimumLayoutSize(parent));
        }

        @Override
        public Dimension maximumLayoutSize(final Container target) {
            return delegate instanceof LayoutManager2 lm2
                    ? lm2.maximumLayoutSize(target)
                    : new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE);
        }

        @Override
        public void addLayoutComponent(final String name, final Component comp) {
            if (delegate != null) {
                delegate.addLayoutComponent(name, comp);
            }
        }

        @Override
        public void addLayoutComponent(final Component comp, final Object constraints) {
            if (delegate instanceof LayoutManager2 lm2) {
                lm2.addLayoutComponent(comp, constraints);
            }
        }

        @Override
        public void removeLayoutComponent(final Component comp) {
            if (delegate != null) {
                delegate.removeLayoutComponent(comp);
            }
        }

        @Override
        public float getLayoutAlignmentX(final Container target) {
            return delegate instanceof LayoutManager2 lm2 ? lm2.getLayoutAlignmentX(target) : 0.0F;
        }

        @Override
        public float getLayoutAlignmentY(final Container target) {
            return delegate instanceof LayoutManager2 lm2 ? lm2.getLayoutAlignmentY(target) : 0.0F;
        }

        @Override
        public void invalidateLayout(final Container target) {
            if (delegate instanceof LayoutManager2 lm2) {
                lm2.invalidateLayout(target);
            }
        }
    }
}
