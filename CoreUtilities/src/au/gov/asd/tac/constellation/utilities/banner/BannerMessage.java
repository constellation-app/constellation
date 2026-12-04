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
package au.gov.asd.tac.constellation.utilities.banner;

import java.awt.Color;
import java.net.URI;
import java.util.Objects;

/**
 * A single message to display as a row in the banner at the top of the main window.
 * <p>
 * Messages are shown in priority order, where 1 is the highest priority. Priority 1 messages cannot be dismissed.
 * A message can have a link, which is shown as underlined link text: either a part of the message, or text added to
 * the end of it.
 *
 * @author daceiankelly
 */
public final class BannerMessage {

    public static final Color DEFAULT_BACKGROUND = new Color(255, 204, 0);
    public static final Color DEFAULT_FOREGROUND = Color.BLACK;

    /**
     * The highest priority. Messages with this priority cannot be dismissed.
     */
    public static final int HIGHEST_PRIORITY = 1;

    /**
     * The priority of messages that do not set one.
     */
    public static final int DEFAULT_PRIORITY = 5;

    /**
     * The link text added to the end of a message that has a link but no link text.
     */
    public static final String DEFAULT_LINK_TEXT = "(click here)";

    private final String id;
    private final String text;
    private final Color background;
    private final Color foreground;
    private final int priority;
    private final URI link;
    private final String linkText;

    /**
     * Create a banner message.
     *
     * @param id A stable identifier, used to remember dismissals. If null or blank, the text is used.
     * @param text The text to display.
     * @param background The background color, or null for {@link #DEFAULT_BACKGROUND}.
     * @param foreground The text color, or null for {@link #DEFAULT_FOREGROUND}.
     * @param priority The priority, where 1 is the highest. Values below 1 are treated as 1.
     * @param link An optional link, or null.
     * @param linkText The part of the text to show as the link. If null, blank or not found in the text, it is added
     * to the end of the text ({@link #DEFAULT_LINK_TEXT} if null or blank). Ignored if there is no link.
     */
    public BannerMessage(final String id, final String text, final Color background, final Color foreground,
            final int priority, final URI link, final String linkText) {
        final String trimmedText = Objects.requireNonNull(text, "text").trim();
        this.id = id == null || id.isBlank() ? trimmedText : id.trim();
        this.background = background == null ? DEFAULT_BACKGROUND : background;
        this.foreground = foreground == null ? DEFAULT_FOREGROUND : foreground;
        this.priority = Math.max(HIGHEST_PRIORITY, priority);
        this.link = link;

        if (link == null) {
            this.text = trimmedText;
            this.linkText = null;
        } else {
            final String wanted = linkText == null || linkText.isBlank() ? DEFAULT_LINK_TEXT : linkText.trim();
            // add the link text to the end of the message if it is not already part of it
            this.text = trimmedText.contains(wanted) ? trimmedText : trimmedText + " " + wanted;
            this.linkText = wanted;
        }
    }

    /**
     * Create a banner message without a link.
     *
     * @param id A stable identifier, used to remember dismissals. If null or blank, the text is used.
     * @param text The text to display.
     * @param background The background color, or null for {@link #DEFAULT_BACKGROUND}.
     * @param foreground The text color, or null for {@link #DEFAULT_FOREGROUND}.
     * @param priority The priority, where 1 is the highest.
     */
    public BannerMessage(final String id, final String text, final Color background, final Color foreground, final int priority) {
        this(id, text, background, foreground, priority, null, null);
    }

    public String getId() {
        return id;
    }

    /**
     * @return The full text to display, including the link text if there is a link.
     */
    public String getText() {
        return text;
    }

    public Color getBackground() {
        return background;
    }

    public Color getForeground() {
        return foreground;
    }

    /**
     * @return The priority, where 1 is the highest.
     */
    public int getPriority() {
        return priority;
    }

    /**
     * @return true if the user can dismiss this message: every message except priority 1.
     */
    public boolean isDismissible() {
        return priority > HIGHEST_PRIORITY;
    }

    /**
     * @return The link, or null if there is none.
     */
    public URI getLink() {
        return link;
    }

    /**
     * @return The part of {@link #getText()} shown as the link, or null if there is no link.
     */
    public String getLinkText() {
        return linkText;
    }

    /**
     * @return The text before the link text, or the whole text if there is no link.
     */
    public String getTextBeforeLink() {
        return linkText == null ? text : text.substring(0, text.indexOf(linkText));
    }

    /**
     * @return The text after the link text, or an empty string if there is no link.
     */
    public String getTextAfterLink() {
        return linkText == null ? "" : text.substring(text.indexOf(linkText) + linkText.length());
    }

    @Override
    public boolean equals(final Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof BannerMessage other)) {
            return false;
        }
        return priority == other.priority
                && id.equals(other.id)
                && text.equals(other.text)
                && background.equals(other.background)
                && foreground.equals(other.foreground)
                && Objects.equals(link, other.link)
                && Objects.equals(linkText, other.linkText);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, text, background, foreground, priority, link, linkText);
    }

    @Override
    public String toString() {
        return "BannerMessage{id=" + id + ", priority=" + priority + ", text=" + text + "}";
    }
}
