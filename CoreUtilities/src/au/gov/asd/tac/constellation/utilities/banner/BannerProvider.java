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

import java.util.List;
import javax.swing.event.ChangeListener;

/**
 * A source of messages for the banner displayed at the top of the main window.
 * <p>
 * Implementations are registered with {@code @ServiceProvider(service = BannerProvider.class)} and found with
 * {@link org.openide.util.Lookup}. Messages from all providers are shown in priority order (1 first); messages with
 * the same priority keep provider order ({@code position}) and the order each provider returns them. The banner shows
 * 3 rows, and any further messages are listed in a pop-out window opened from the third row.
 *
 * @author daceiankelly
 */
public interface BannerProvider {

    /**
     * Get the messages this provider currently wants to show.
     * <p>
     * This is called on the Event Dispatch Thread, so it must return quickly. Providers that need to do slow work,
     * such as network access, should do it in the background, cache the result, and call their change listeners
     * when it is ready.
     *
     * @return The current messages, never null.
     */
    List<BannerMessage> getMessages();

    /**
     * Add a listener to be told when this provider's messages change. Listeners may be called on any thread.
     *
     * @param listener The listener.
     */
    default void addChangeListener(final ChangeListener listener) {
        // providers whose messages never change do not need to notify anyone
    }

    /**
     * Remove a listener added with {@link #addChangeListener(ChangeListener)}.
     *
     * @param listener The listener.
     */
    default void removeChangeListener(final ChangeListener listener) {
        // providers whose messages never change do not need to notify anyone
    }
}
