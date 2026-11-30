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
package au.gov.asd.tac.constellation.views.conversationview.providers;

import au.gov.asd.tac.constellation.graph.Graph;
import au.gov.asd.tac.constellation.graph.GraphReadMethods;
import au.gov.asd.tac.constellation.graph.schema.analytic.concept.TemporalConcept;
import au.gov.asd.tac.constellation.utilities.javafx.JavafxStyleManager;
import au.gov.asd.tac.constellation.utilities.temporal.TemporalFormatting;
import au.gov.asd.tac.constellation.views.conversationview.components.ConversationMessage;
import au.gov.asd.tac.constellation.views.conversationview.components.SelectableLabel;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.Objects;
import javafx.scene.layout.Region;
import javax.swing.SwingUtilities;

/**
 * A ConversationDatetimeProvider provides datetimes for a bubble based on the
 * properties of the message. The Provider simply creates a datetime for a
 * bubble based on the datetime attribute of a transaction.
 *
 * @author sirius
 */
public class ConversationDatetimeProvider {
    
    public void updateDatetimes(final GraphReadMethods graph, final Collection<ConversationMessage> messages) {
        assert !SwingUtilities.isEventDispatchThread();
        if (messages.isEmpty()) {
            return; // No messages means nothing to do.
        }
        final int datetimeAttribute = TemporalConcept.TransactionAttribute.DATETIME.get(graph);
        if (datetimeAttribute == Graph.NOT_FOUND) {
            for (final ConversationMessage message : messages) {
                message.setDatetime(null);
            }
        } else {
            for (final ConversationMessage message : messages) {
                final ZonedDateTime dateTime = (ZonedDateTime) graph.getObjectValue(datetimeAttribute, message.getTransaction());
                message.setDatetime(dateTime == null ? null : new DefaultConversationDatetime(dateTime, TemporalFormatting.ZONED_DATE_TIME_FORMATTER));
            }
        }

    }

    protected static class DefaultConversationDatetime implements ConversationDatetime {

        private final ZonedDateTime date;
        private final DateTimeFormatter formatter;

        public DefaultConversationDatetime(final ZonedDateTime date, final DateTimeFormatter dateFormat) {
            this.date = date;
            this.formatter = dateFormat;
        }

        @Override
        public ZonedDateTime getDate() {
            return date;
        }

        @Override
        public Region createContent() {
            final String timestampString = date != null ? date.format(formatter) : "<unknown>";
            return new SelectableLabel(
                    timestampString, 
                    false, 
                    JavafxStyleManager.isDarkTheme() ? "-fx-text-fill: white; -fx-font-size: 0.85em; " : " -fx-font-size: 0.85em; ",
                    null, 
                    null
            );
        }

        @Override
        public int compareTo(final ConversationDatetime o) {
            return date.compareTo(((DefaultConversationDatetime) o).date);
        }

        @Override
        public int hashCode() {
            int hash = 7;
            hash = 13 * hash + Objects.hashCode(this.date);
            hash = 13 * hash + Objects.hashCode(this.formatter);
            return hash;
        }

        @Override
        public boolean equals(final Object obj) {
            if (this == obj) {
                return true;
            }
            if (obj == null || getClass() != obj.getClass()) {
                return false;
            }
            
            final DefaultConversationDatetime other = (DefaultConversationDatetime) obj;
            return Objects.equals(this.date, other.date)
                    && Objects.equals(this.formatter, other.formatter);
        }
        
    }
}
