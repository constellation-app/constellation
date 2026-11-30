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
import au.gov.asd.tac.constellation.graph.schema.analytic.concept.ContentConcept;
import au.gov.asd.tac.constellation.graph.schema.visual.concept.VisualConcept;
import au.gov.asd.tac.constellation.views.conversationview.components.ConversationMessage;
import au.gov.asd.tac.constellation.views.conversationview.ConversationSide;
import java.util.ArrayList;
import java.util.List;
import static org.testng.Assert.assertEquals;
import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * Test class for ConversationMessageProvider
 * 
 * @author Delphinus8821
 */
public class ConversationMessageProviderNGTest {
    
    private StoreGraph graph;
    
    private int vxId1;
    private int vxId2;
    
    private int tnId1;
    private int tnId2;
    private int tnId3;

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

        final int contentAttributeId = ContentConcept.TransactionAttribute.CONTENT.ensure(graph);

        vxId1 = graph.addVertex();
        vxId2 = graph.addVertex();
        tnId1 = graph.addTransaction(vxId1, vxId2, true);
        tnId2 = graph.addTransaction(vxId2, vxId1, true);
        tnId3 = graph.addTransaction(vxId1, vxId2, false);

        graph.setStringValue(contentAttributeId, tnId1, "first message");
        graph.setStringValue(contentAttributeId, tnId2, "second message");
        graph.setStringValue(contentAttributeId, tnId3, "third message");
    }

    @AfterMethod
    public void tearDownMethod() throws Exception {
        // Not currently required
    }

    /**
     * Test of getMessages method, of class ConversationMessageProvider. Vertex selected.
     */
    @Test
    public void testGetMessagesVertexSelected() {
        System.out.println("getMessagesVertexSelected");
        
        final int vertexSelectedAttribute = VisualConcept.VertexAttribute.SELECTED.ensure(graph);
        graph.setBooleanValue(vertexSelectedAttribute, vxId1, true);
        
        final ConversationMessageProvider instance = new ConversationMessageProvider();
        
        final List<ConversationMessage> messages = new ArrayList<>();
        final ConversationMessage message1 = new ConversationMessage(tnId1, vxId1, ConversationSide.LEFT);
        final ConversationMessage message2 = new ConversationMessage(tnId2, vxId2, ConversationSide.RIGHT);
        messages.add(message1);
        messages.add(message2);
        
        final List<ConversationMessage> resultMessages = new ArrayList<>();
        instance.getMessages(graph, resultMessages);
        
        assertEquals(resultMessages, messages);      
        assertEquals(instance.getTotalMessageCount(), 2);
    }
    
    /**
     * Test of getMessages method, of class ConversationMessageProvider. Transaction selected
     */
    @Test
    public void testGetMessagesTransactionSelected() {
        System.out.println("getMessagesTransactionSelected");
        
        final int transactionSelectedAttribute = VisualConcept.TransactionAttribute.SELECTED.ensure(graph);
        graph.setBooleanValue(transactionSelectedAttribute, tnId2, true);
        
        final ConversationMessageProvider instance = new ConversationMessageProvider();
        
        final List<ConversationMessage> messages = new ArrayList<>();
        final ConversationMessage message = new ConversationMessage(tnId2, vxId2, ConversationSide.LEFT);
        messages.add(message);
        
        final List<ConversationMessage> resultMessages = new ArrayList<>();
        instance.getMessages(graph, resultMessages);
        
        assertEquals(resultMessages, messages);      
        assertEquals(instance.getTotalMessageCount(), 1);
    }
    
    /**
     * Test of getMessages method, of class ConversationMessageProvider. Undirected Transaction selected
     */
    @Test
    public void testGetMessagesUndirectedTransactionSelected() {
        System.out.println("getMessagesUndirectedTransactionSelected");
        
        final int transactionSelectedAttribute = VisualConcept.TransactionAttribute.SELECTED.ensure(graph);
        graph.setBooleanValue(transactionSelectedAttribute, tnId3, true);
        
        final ConversationMessageProvider instance = new ConversationMessageProvider();
        
        final List<ConversationMessage> resultMessages = new ArrayList<>();
        instance.getMessages(graph, resultMessages);
        
        // because the selected transaction is undirected, it's message shouldn't be added
        assertEquals(resultMessages, new ArrayList<>());      
        assertEquals(instance.getTotalMessageCount(), 0);
    }
}
