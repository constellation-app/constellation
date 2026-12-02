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
 *
 * @author daceiankelly
 */
public final class BannerMessage {

    public static final Color DEFAULT_BACKGROUND = new Color(255, 204, 0);
    public static final Color DEFAULT_FOREGROUND = Color.BLACK;

    private final String id;
    private final String text;
    private final Color background;
    private final Color foreground;
    private final boolean important;
    private final URI link;

    /**
     * Create a banner message.
     *
     * @param id A stable identifier, used to remember dismissals. If null or blank, the text is used.
     * @param text The text to display.
     * @param background The background color, or null for {@link #DEFAULT_BACKGROUND}.
     * @param foreground The text color, or null for {@link #DEFAULT_FOREGROUND}.
     * @param important Important messages are always shown and cannot be dismissed.
     * @param link An optional link opened when the message is clicked, or null.
     */
    public BannerMessage(final String id, final String text, final Color background, final Color foreground,
            final boolean important, final URI link) {
        this.text = Objects.requireNonNull(text, "text").trim();
        this.id = id == null || id.isBlank() ? this.text : id.trim();
        this.background = background == null ? DEFAULT_BACKGROUND : background;
        this.foreground = foreground == null ? DEFAULT_FOREGROUND : foreground;
        this.important = important;
        this.link = link;
    }

    public String getId() {
        return id;
    }

    public String getText() {
        return text;
    }

    public Color getBackground() {
        return background;
    }

    public Color getForeground() {
        return foreground;
    }

    public boolean isImportant() {
        return important;
    }

    /**
     * @return The link to open when the message is clicked, or null if there is none.
     */
    public URI getLink() {
        return link;
    }

    @Override
    public boolean equals(final Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof BannerMessage other)) {
            return false;
        }
        return important == other.important
                && id.equals(other.id)
                && text.equals(other.text)
                && background.equals(other.background)
                && foreground.equals(other.foreground)
                && Objects.equals(link, other.link);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, text, background, foreground, important, link);
    }

    @Override
    public String toString() {
        return "BannerMessage{id=" + id + ", text=" + text + ", important=" + important + "}";
    }
}
