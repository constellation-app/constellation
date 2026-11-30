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

import au.gov.asd.tac.constellation.graph.StoreGraph;
import au.gov.asd.tac.constellation.graph.schema.Schema;
import au.gov.asd.tac.constellation.graph.schema.SchemaFactoryUtilities;
import au.gov.asd.tac.constellation.graph.schema.analytic.AnalyticSchemaFactory;
import au.gov.asd.tac.constellation.views.conversationview.components.ConversationMessage;
import au.gov.asd.tac.constellation.views.conversationview.ConversationSide;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.List;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;
import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 *
 * @author antares
 */
public class ConversationBackgroundProviderNGTest {

    @BeforeClass
    public static void setUpClass() throws Exception {
        // Not currently required
    }

    @AfterClass
    public static void tearDownClass() throws Exception {
        // Not currently required
    }

    @BeforeMethod
    public void setUpMethod() throws Exception {
        // Not currently required
    }

    @AfterMethod
    public void tearDownMethod() throws Exception {
        // Not currently required
    }

    /**
     * Test of updateMessageBackgrounds method, of class ConversationBackgroundProvider.
     */
    @Test
    public void testUpdateMessageBackgrounds() {
        System.out.println("updateMessageBackgrounds");
        
        final Schema schema = SchemaFactoryUtilities.getSchemaFactory(AnalyticSchemaFactory.ANALYTIC_SCHEMA_ID).createSchema();
        final StoreGraph graph = new StoreGraph(schema);
        
        final int vxId1 = graph.addVertex();
        final int vxId2 = graph.addVertex();
        
        final int tnId1 = graph.addTransaction(vxId1, vxId2, true);
        final int tnId2 = graph.addTransaction(vxId2, vxId1, true);
        final int tnId3 = graph.addTransaction(vxId2, vxId1, true);
        
        final ConversationMessage message1 = new ConversationMessage(tnId1, vxId1, ConversationSide.LEFT);
        final ConversationMessage message2 = new ConversationMessage(tnId2, vxId2, ConversationSide.RIGHT);
        final ConversationMessage message3 = new ConversationMessage(tnId3, vxId2, ConversationSide.RIGHT);
        
        final ConversationDatetime dateTime1 = mock(ConversationDatetime.class);
        final ConversationDatetime dateTime2 = mock(ConversationDatetime.class);
        final ConversationDatetime dateTime3 = mock(ConversationDatetime.class);
        
        when(dateTime1.getDate()).thenReturn(ZonedDateTime.of(2000, 1, 1, 0, 0, 0, 0, ZoneId.of("UTC")));
        when(dateTime2.getDate()).thenReturn(ZonedDateTime.of(2000, 1, 1, 1, 0, 0, 0, ZoneId.of("UTC")));
        when(dateTime3.getDate()).thenReturn(ZonedDateTime.of(2000, 1, 2, 2, 0, 0, 0, ZoneId.of("UTC")));
        
        message1.setDatetime(dateTime1);
        message2.setDatetime(dateTime2);
        message3.setDatetime(dateTime3);
        
        assertNull(message1.getBackgroundColor());
        assertNull(message2.getBackgroundColor());
        assertNull(message3.getBackgroundColor());
        
        final List<ConversationMessage> messages = Arrays.asList(message1, message2, message3);
        final ConversationBackgroundProvider instance = new ConversationBackgroundProvider();
        instance.updateMessageBackgrounds(graph, messages);
        
        assertEquals(message1.getBackgroundColor(), "transparent");
        assertEquals(message2.getBackgroundColor(), "transparent");
        assertEquals(message3.getBackgroundColor(), "rgb(200, 200, 200)");
    }
}
