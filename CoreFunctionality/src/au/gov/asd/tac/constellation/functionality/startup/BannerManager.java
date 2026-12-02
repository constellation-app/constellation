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
import java.awt.Dimension;
import java.awt.Font;
import java.awt.LayoutManager;
import java.awt.LayoutManager2;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.net.MalformedURLException;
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
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.plaf.basic.BasicHTML;
import org.openide.awt.HtmlBrowser;
import org.openide.util.Lookup;
import org.openide.util.NbPreferences;

/**
 * Shows banner messages from every registered {@link BannerProvider} as 16px rows across the top of the main window,
 * directly below the title bar and menu bar and above the toolbars and application content.
 * <p>
 * At most {@value #MAX_ROWS} rows are shown: important messages first, then in provider and message order.
 * Non-important messages have a dismiss button, and dismissals are remembered between sessions. When there are no
 * messages to show, the banner takes up no space.
 *
 * @author daceiankelly
 */
public final class BannerManager {

    private static final Logger LOGGER = Logger.getLogger(BannerManager.class.getName());

    public static final int ROW_HEIGHT = 16;
    public static final int MAX_ROWS = 3;

    static final String DISMISSED_KEY = "bannerDismissedIds";
    static final int MAX_REMEMBERED_DISMISSALS = 100;
    static final String ROW_NAME_PREFIX = "bannerRow:";
    static final String DISMISS_NAME = "bannerDismiss";

    private final List<? extends BannerProvider> providers;
    private final Preferences prefs;
    private final JPanel panel;

    BannerManager(final Collection<? extends BannerProvider> providers, final Preferences prefs) {
        this.providers = List.copyOf(providers);
        this.prefs = prefs;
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
     * @return The panel holding the banner rows.
     */
    JPanel getPanel() {
        return panel;
    }

    /**
     * @return The height the banner currently takes up.
     */
    int getBannerHeight() {
        return panel.isVisible() ? panel.getComponentCount() * ROW_HEIGHT : 0;
    }

    /**
     * Rebuild the banner rows from the providers' current messages. Must be called on the Event Dispatch Thread.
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

        final List<BannerMessage> shown = select(all, getDismissedIds());
        panel.removeAll();
        for (final BannerMessage message : shown) {
            panel.add(createRow(message));
        }
        panel.setVisible(!shown.isEmpty());

        final JRootPane rootPane = SwingUtilities.getRootPane(panel);
        if (rootPane != null) {
            rootPane.revalidate();
            rootPane.repaint();
        }
    }

    /**
     * Choose the messages to show: drop dismissed non-important messages and duplicate ids, put important messages
     * first (otherwise keeping the given order), and keep at most {@value #MAX_ROWS}.
     *
     * @param messages All messages, in provider order.
     * @param dismissed The ids of messages the user has dismissed.
     * @return The messages to show, in display order.
     */
    static List<BannerMessage> select(final List<BannerMessage> messages, final Set<String> dismissed) {
        final Map<String, BannerMessage> unique = new LinkedHashMap<>();
        for (final BannerMessage message : messages) {
            if (message != null && (message.isImportant() || !dismissed.contains(message.getId()))) {
                unique.putIfAbsent(message.getId(), message);
            }
        }
        return unique.values().stream()
                .sorted(Comparator.comparing(message -> !message.isImportant())) // stable sort: important first
                .limit(MAX_ROWS)
                .collect(Collectors.toUnmodifiableList());
    }

    /**
     * Dismiss a message so it is no longer shown, now or in later sessions. Important messages cannot be dismissed.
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

    private JPanel createRow(final BannerMessage message) {
        final JPanel row = new JPanel(new BorderLayout());
        row.setName(ROW_NAME_PREFIX + message.getId());
        row.setOpaque(true);
        row.setBackground(message.getBackground());
        row.setPreferredSize(new Dimension(0, ROW_HEIGHT));
        row.setMinimumSize(new Dimension(0, ROW_HEIGHT));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, ROW_HEIGHT));

        final JLabel label = new JLabel("", SwingConstants.CENTER);
        // announcement text may come from a remote file, so never render it as HTML
        // (this must be set before the text)
        label.putClientProperty("html.disable", Boolean.TRUE);
        label.setText(message.getText());
        label.setForeground(message.getForeground());
        label.setFont(label.getFont().deriveFont(Font.BOLD, 11F));
        if (!BasicHTML.isHTMLString(message.getText())) {
            label.setToolTipText(message.getLink() == null ? message.getText() : message.getText() + " (" + message.getLink() + ")");
        }
        if (message.getLink() != null) {
            label.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            label.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(final MouseEvent e) {
                    openLink(message);
                }
            });
        }
        row.add(label, BorderLayout.CENTER);

        if (!message.isImportant()) {
            final JLabel dismiss = new JLabel("×");
            dismiss.setName(DISMISS_NAME);
            dismiss.setForeground(message.getForeground());
            dismiss.setFont(dismiss.getFont().deriveFont(Font.BOLD, 12F));
            dismiss.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
            dismiss.setToolTipText("Dismiss");
            dismiss.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            dismiss.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(final MouseEvent e) {
                    dismiss(message.getId());
                }
            });
            row.add(dismiss, BorderLayout.EAST);
            // balance the dismiss button so the text stays centered across the window
            row.add(Box.createHorizontalStrut(dismiss.getPreferredSize().width), BorderLayout.WEST);
        }
        return row;
    }

    private static void openLink(final BannerMessage message) {
        try {
            HtmlBrowser.URLDisplayer.getDefault().showURL(message.getLink().toURL());
        } catch (final MalformedURLException | IllegalArgumentException ex) {
            LOGGER.log(Level.WARNING, "Unable to open banner link " + message.getLink(), ex);
        }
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
