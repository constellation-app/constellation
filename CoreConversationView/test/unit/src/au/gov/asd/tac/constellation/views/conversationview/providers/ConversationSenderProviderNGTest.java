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
import au.gov.asd.tac.constellation.graph.schema.visual.concept.VisualConcept;
import au.gov.asd.tac.constellation.utilities.icon.AnalyticIconProvider;
import au.gov.asd.tac.constellation.views.conversationview.components.ConversationMessage;
import au.gov.asd.tac.constellation.views.conversationview.ConversationSide;
import au.gov.asd.tac.constellation.views.conversationview.providers.ConversationSenderProvider.DefaultConversationSender;
import java.util.ArrayList;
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
public class ConversationSenderProviderNGTest {
    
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
     * Test of updateMessageSenders method, of class ConversationSenderProvider.
     */
    @Test
    public void testUpdateMessageSenders() {
        System.out.println("updateMessageSenders");
        
        final Schema schema = SchemaFactoryUtilities.getSchemaFactory(AnalyticSchemaFactory.ANALYTIC_SCHEMA_ID).createSchema();
        final StoreGraph graph = new StoreGraph(schema);
        
        final int vxId1 = graph.addVertex();
        final int vxId2 = graph.addVertex();
        
        final int tnId1 = graph.addTransaction(vxId1, vxId2, true);
        final int tnId2 = graph.addTransaction(vxId2, vxId1, true);
        final int tnId3 = graph.addTransaction(vxId2, vxId1, true);
        
        final int identifierAttributeId = VisualConcept.VertexAttribute.IDENTIFIER.ensure(graph);
        final int iconAttributeId = VisualConcept.VertexAttribute.FOREGROUND_ICON.ensure(graph);
        
        graph.setStringValue(identifierAttributeId, vxId1, "Some node");
        graph.setStringValue(identifierAttributeId, vxId2, "node 2");
        
        graph.setObjectValue(iconAttributeId, vxId1, AnalyticIconProvider.BIKE);
        graph.setObjectValue(iconAttributeId, vxId2, AnalyticIconProvider.STAR);
        
        final ConversationMessage message1 = new ConversationMessage(tnId1, vxId1, ConversationSide.LEFT);
        final ConversationMessage message2 = new ConversationMessage(tnId2, vxId2, ConversationSide.RIGHT);
        final ConversationMessage message3 = new ConversationMessage(tnId3, vxId2, ConversationSide.RIGHT);
        
        assertNull(message1.getSenderContent());
        assertNull(message2.getSenderContent());
        assertNull(message3.getSenderContent());
        
        final List<String> senderAttributes = Arrays.asList(VisualConcept.VertexAttribute.IDENTIFIER.getName());
        
        final List<ConversationMessage> messages = Arrays.asList(message1, message2, message3);
        final ConversationSenderProvider instance = new ConversationSenderProvider();
        instance.updateMessageSenders(graph, messages, senderAttributes);
        
        final List<String> sender1Content = new ArrayList<>();
        sender1Content.add("Some node");
        final List<String> sender2Content = new ArrayList<>();
        sender2Content.add("node 2");
        
        assertEquals(message1.getSenderContent(), new DefaultConversationSender(sender1Content, AnalyticIconProvider.BIKE.buildImage()));
        assertEquals(message2.getSenderContent(), new DefaultConversationSender(sender2Content, AnalyticIconProvider.STAR.buildImage()));
        assertEquals(message3.getSenderContent(), new DefaultConversationSender(sender2Content, AnalyticIconProvider.STAR.buildImage()));
    }
}
