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
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotEquals;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;
import org.testng.annotations.Test;

/**
 * Tests for {@link BannerMessage}.
 *
 * @author daceiankelly
 */
public class BannerMessageNGTest {

    private static final URI LINK = URI.create("https://example.com/details");

    @Test
    public void defaults() {
        final BannerMessage message = new BannerMessage(null, "  Hello  ", null, null, BannerMessage.DEFAULT_PRIORITY);
        assertEquals(message.getText(), "Hello");
        assertEquals(message.getId(), "Hello", "the text is the id when none is given");
        assertEquals(message.getBackground(), BannerMessage.DEFAULT_BACKGROUND);
        assertEquals(message.getForeground(), BannerMessage.DEFAULT_FOREGROUND);
        assertEquals(message.getPriority(), 5);
        assertNull(message.getLink());
        assertNull(message.getLinkText());
        assertEquals(message.getTextBeforeLink(), "Hello");
        assertEquals(message.getTextAfterLink(), "");
    }

    @Test
    public void colours() {
        final BannerMessage message = new BannerMessage("a", "Hello", Color.RED, Color.WHITE, 3);
        assertEquals(message.getBackground(), Color.RED);
        assertEquals(message.getForeground(), Color.WHITE);
    }

    @Test(expectedExceptions = NullPointerException.class)
    public void textIsRequired() {
        new BannerMessage("a", null, null, null, 5);
    }

    @Test
    public void priorityOneCannotBeDismissed() {
        assertFalse(new BannerMessage("a", "Hello", null, null, 1).isDismissible());
    }

    @Test
    public void otherPrioritiesCanBeDismissed() {
        assertTrue(new BannerMessage("a", "Hello", null, null, 2).isDismissible());
        assertTrue(new BannerMessage("a", "Hello", null, null, 99).isDismissible());
    }

    @Test
    public void priorityBelowOneBecomesOne() {
        final BannerMessage message = new BannerMessage("a", "Hello", null, null, -4);
        assertEquals(message.getPriority(), BannerMessage.HIGHEST_PRIORITY);
        assertFalse(message.isDismissible());
    }

    @Test
    public void linkTextInsideMessage() {
        final BannerMessage message = new BannerMessage("a", "Read the release notes for more", null, null, 5, LINK, "release notes");
        assertEquals(message.getText(), "Read the release notes for more");
        assertEquals(message.getTextBeforeLink(), "Read the ");
        assertEquals(message.getLinkText(), "release notes");
        assertEquals(message.getTextAfterLink(), " for more");
    }

    @Test
    public void linkTextAtEndOfMessage() {
        final BannerMessage message = new BannerMessage("a", "Upgrade now (click_here)", null, null, 5, LINK, "(click_here)");
        assertEquals(message.getTextBeforeLink(), "Upgrade now ");
        assertEquals(message.getLinkText(), "(click_here)");
        assertEquals(message.getTextAfterLink(), "");
    }

    @Test
    public void defaultLinkTextIsAdded() {
        final BannerMessage message = new BannerMessage("a", "Upgrade now", null, null, 5, LINK, " ");
        assertEquals(message.getText(), "Upgrade now (click here)");
        assertEquals(message.getLinkText(), BannerMessage.DEFAULT_LINK_TEXT);
        assertEquals(message.getTextBeforeLink(), "Upgrade now ");
        assertEquals(message.getTextAfterLink(), "");
    }

    @Test
    public void linkTextNotInMessageIsAdded() {
        final BannerMessage message = new BannerMessage("a", "Upgrade now", null, null, 5, LINK, "download");
        assertEquals(message.getText(), "Upgrade now download");
        assertEquals(message.getTextBeforeLink(), "Upgrade now ");
        assertEquals(message.getLinkText(), "download");
    }

    @Test
    public void linkTextWithoutLinkIsIgnored() {
        final BannerMessage message = new BannerMessage("a", "Upgrade now", null, null, 5, null, "download");
        assertEquals(message.getText(), "Upgrade now");
        assertNull(message.getLinkText());
    }

    @Test
    public void linkTextMatchesFirstOccurrence() {
        final BannerMessage message = new BannerMessage("a", "here and here", null, null, 5, LINK, "here");
        assertEquals(message.getTextBeforeLink(), "");
        assertEquals(message.getTextAfterLink(), " and here");
    }

    @Test
    public void equality() {
        final BannerMessage a = new BannerMessage("a", "Hello", null, null, 5, LINK, null);
        final BannerMessage b = new BannerMessage("a", "Hello", null, null, 5, LINK, null);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, new BannerMessage("a", "Hello", null, null, 4, LINK, null));
        assertNotEquals(a, new BannerMessage("a", "Hello", null, null, 5));
    }
}
