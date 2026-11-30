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
import au.gov.asd.tac.constellation.graph.schema.analytic.concept.TemporalConcept;
import au.gov.asd.tac.constellation.utilities.temporal.TemporalFormatting;
import au.gov.asd.tac.constellation.views.conversationview.components.ConversationMessage;
import au.gov.asd.tac.constellation.views.conversationview.ConversationSide;
import au.gov.asd.tac.constellation.views.conversationview.providers.ConversationDatetimeProvider.DefaultConversationDatetime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.List;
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
public class ConversationDatetimeProviderNGTest {
    
    private StoreGraph graph;
    
    private int tnId1;
    private int tnId2;
    private int tnId3;
    
    private ConversationMessage message1;
    private ConversationMessage message2;
    private ConversationMessage message3;
    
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
        final Schema schema = SchemaFactoryUtilities.getSchemaFactory(AnalyticSchemaFactory.ANALYTIC_SCHEMA_ID).createSchema();
        graph = new StoreGraph(schema);
        
        final int vxId1 = graph.addVertex();
        final int vxId2 = graph.addVertex();
        
        tnId1 = graph.addTransaction(vxId1, vxId2, true);
        tnId2 = graph.addTransaction(vxId2, vxId1, true);
        tnId3 = graph.addTransaction(vxId2, vxId1, true);
        
        message1 = new ConversationMessage(tnId1, vxId1, ConversationSide.LEFT);
        message2 = new ConversationMessage(tnId2, vxId2, ConversationSide.RIGHT);
        message3 = new ConversationMessage(tnId3, vxId2, ConversationSide.RIGHT);
    }

    @AfterMethod
    public void tearDownMethod() throws Exception {
        // Not currently required
    }

    /**
     * Test of updateDatetimes method, of class ConversationDatetimeProvider. No datetime attribute on the graph.
     */
    @Test
    public void testUpdateDatetimesNoDatetimeAttribute() {
        System.out.println("updateDatetimesNoDatetimeAttribute");
        
        assertNull(message1.getDatetime());
        assertNull(message2.getDatetime());
        assertNull(message3.getDatetime());
        
        final List<ConversationMessage> messages = Arrays.asList(message1, message2, message3);
        final ConversationDatetimeProvider instance = new ConversationDatetimeProvider();
        instance.updateDatetimes(graph, messages);
        
        assertNull(message1.getDatetime());
        assertNull(message2.getDatetime());
        assertNull(message3.getDatetime());
    }
    
    /**
     * Test of updateDatetimes method, of class ConversationDatetimeProvider.
     */
    @Test
    public void testUpdateDatetimes() {
        System.out.println("updateDatetimes");
        
        final int datetimeAttribute = TemporalConcept.TransactionAttribute.DATETIME.ensure(graph);
        
        final ZonedDateTime dateTime1 = ZonedDateTime.of(2000, 1, 1, 0, 0, 0, 0, ZoneId.of("UTC"));
        final ZonedDateTime dateTime2 = ZonedDateTime.of(2000, 1, 1, 1, 0, 0, 0, ZoneId.of("UTC"));
        final ZonedDateTime dateTime3 = ZonedDateTime.of(2000, 1, 2, 2, 0, 0, 0, ZoneId.of("UTC"));
        
        graph.setObjectValue(datetimeAttribute, tnId1, dateTime1);
        graph.setObjectValue(datetimeAttribute, tnId2, dateTime2);
        graph.setObjectValue(datetimeAttribute, tnId3, dateTime3);
        
        assertNull(message1.getDatetime());
        assertNull(message2.getDatetime());
        assertNull(message3.getDatetime());
        
        final List<ConversationMessage> messages = Arrays.asList(message1, message2, message3);
        final ConversationDatetimeProvider instance = new ConversationDatetimeProvider();
        instance.updateDatetimes(graph, messages);
        
        assertEquals(message1.getDatetime(), new DefaultConversationDatetime(dateTime1, TemporalFormatting.ZONED_DATE_TIME_FORMATTER));
        assertEquals(message2.getDatetime(), new DefaultConversationDatetime(dateTime2, TemporalFormatting.ZONED_DATE_TIME_FORMATTER));
        assertEquals(message3.getDatetime(), new DefaultConversationDatetime(dateTime3, TemporalFormatting.ZONED_DATE_TIME_FORMATTER));
    }
}
