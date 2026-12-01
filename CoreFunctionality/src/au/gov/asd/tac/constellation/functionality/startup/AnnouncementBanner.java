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

import au.gov.asd.tac.constellation.utilities.color.ConstellationColor;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Rectangle;
import java.awt.LayoutManager;
import java.awt.LayoutManager2;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JRootPane;
import javax.swing.SwingConstants;

/**
 * A fixed height, full width announcement banner displayed across the top
 * of the main application window, directly below the title bar and menu bar
 * and above the toolbars and application content.
 * <p>
 * The banner is configured using the following system properties, which can be
 * set in the application configuration file (e.g. {@code constellation.conf})
 * using {@code -J-D<property>=<value>}:
 * <ul>
 * <li>{@value #TEXT_PROPERTY} - the text to display. If blank or not set, the
 * banner is not shown.</li>
 * <li>{@value #BACKGROUND_PROPERTY} - the background color of the banner.</li>
 * <li>{@value #FOREGROUND_PROPERTY} - the text color of the banner.</li>
 * </ul>
 * Colors can be given as hex values (e.g. {@code #FF0000} or {@code 0xFF0000})
 * or as Constellation named colors (e.g. {@code Red}).
 *
 * @author daceiankelly
 */
public class AnnouncementBanner {

    private static final Logger LOGGER = Logger.getLogger(AnnouncementBanner.class.getName());

    public static final String TEXT_PROPERTY = "constellation.announcement.text";
    public static final String BACKGROUND_PROPERTY = "constellation.announcement.background";
    public static final String FOREGROUND_PROPERTY = "constellation.announcement.foreground";

    public static final int BANNER_HEIGHT = 16;
    public static final Color DEFAULT_BACKGROUND = new Color(255, 204, 0);
    public static final Color DEFAULT_FOREGROUND = Color.BLACK;

    private static final String BANNER_NAME = "constellationAnnouncementBanner";

    private AnnouncementBanner() {
        // Added this private constructor to hide the implicit public one
    }

    /**
     * Get the configured announcement text.
     *
     * @return The trimmed announcement text, or null if it is not set or blank.
     */
    public static String getText() {
        final String text = System.getProperty(TEXT_PROPERTY);
        return text == null || text.isBlank() ? null : text.trim();
    }

    /**
     * Install the announcement banner on the given frame, if announcement text
     * has been configured. Must be called on the Event Dispatch Thread.
     *
     * @param frame The main application frame.
     */
    public static void install(final JFrame frame) {
        final String text = getText();
        if (frame == null || text == null) {
            return;
        }

        final JRootPane rootPane = frame.getRootPane();
        if (rootPane == null) {
            return;
        }

        final JLabel banner = new JLabel(text, SwingConstants.CENTER);
        banner.setName(BANNER_NAME);
        banner.setOpaque(true);
        banner.setBackground(parseColor(System.getProperty(BACKGROUND_PROPERTY), DEFAULT_BACKGROUND));
        banner.setForeground(parseColor(System.getProperty(FOREGROUND_PROPERTY), DEFAULT_FOREGROUND));
        banner.setFont(banner.getFont().deriveFont(Font.BOLD, 11F));
        banner.setToolTipText(text);

        rootPane.getLayeredPane().add(banner, JLayeredPane.FRAME_CONTENT_LAYER);
        applyLayout(rootPane, banner);

        // A Look and Feel change can install a new root pane layout, so re-wrap it if that happens
        rootPane.addPropertyChangeListener("UI", evt -> applyLayout(rootPane, banner));

        rootPane.revalidate();
        rootPane.repaint();
    }

    private static void applyLayout(final JRootPane rootPane, final JLabel banner) {
        final LayoutManager current = rootPane.getLayout();
        if (!(current instanceof BannerRootLayout)) {
            rootPane.setLayout(new BannerRootLayout(current, rootPane, banner));
        }
    }

    /**
     * Parse a color from a configuration value.
     *
     * @param value The configured value.
     * @param defaultColor The color to use if the value is empty or invalid.
     * @return The parsed color, or defaultColor.
     */
    public static Color parseColor(final String value, final Color defaultColor) {
        if (value == null || value.isBlank()) {
            return defaultColor;
        }
        final String trimmed = value.trim();
        try {
            return Color.decode(trimmed);
        } catch (final NumberFormatException ex) {
            // not a hex/decimal value, try a named color below
        }
        try {
            final ConstellationColor named = ConstellationColor.getColorValue(trimmed);
            if (named != null) {
                return named.getJavaColor();
            }
        } catch (final RuntimeException ex) {
            // fall through to the warning below
        }
        LOGGER.log(Level.WARNING, "Invalid announcement banner color ''{0}'', using default", trimmed);
        return defaultColor;
    }

    /**
     * Wraps the root pane's existing layout, reserving a fixed height strip at
     * the top of the content pane for the banner and shifting the content pane down.
     */
    private static final class BannerRootLayout implements LayoutManager2 {

        private final LayoutManager delegate;
        private final JRootPane rootPane;
        private final JLabel banner;

        BannerRootLayout(final LayoutManager delegate, final JRootPane rootPane, final JLabel banner) {
            this.delegate = delegate;
            this.rootPane = rootPane;
            this.banner = banner;
        }

        @Override
        public void layoutContainer(final Container parent) {
            if (delegate != null) {
                delegate.layoutContainer(parent);
            }

            // Place the banner where the content pane starts (below the window title bar and menu bar)
            // and push the content pane down. The title bar and menu bar are left untouched so Look and
            // Feels that draw their own title bar (e.g. FlatLaf) keep working window controls.
            final Container contentPane = rootPane.getContentPane();
            if (contentPane == null) {
                banner.setBounds(0, 0, 0, 0);
                return;
            }
            final Rectangle b = contentPane.getBounds();
            banner.setBounds(b.x, b.y, b.width, BANNER_HEIGHT);
            contentPane.setBounds(b.x, b.y + BANNER_HEIGHT, b.width, Math.max(0, b.height - BANNER_HEIGHT));
        }

        private Dimension addBanner(final Dimension d) {
            return d == null ? new Dimension(0, BANNER_HEIGHT) : new Dimension(d.width, d.height + BANNER_HEIGHT);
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
