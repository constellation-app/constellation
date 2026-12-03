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
package au.gov.asd.tac.constellation.views.conversationview;

import au.gov.asd.tac.constellation.views.conversationview.components.ConversationMessage;
import au.gov.asd.tac.constellation.graph.StoreGraph;
import au.gov.asd.tac.constellation.graph.schema.Schema;
import au.gov.asd.tac.constellation.graph.schema.SchemaFactoryUtilities;
import au.gov.asd.tac.constellation.graph.schema.analytic.AnalyticSchemaFactory;
import au.gov.asd.tac.constellation.graph.schema.analytic.concept.ContentConcept;
import au.gov.asd.tac.constellation.views.conversationview.TextConversationContributionProvider.TextContribution;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;
import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 *
 * @author antares
 */
public class TextConversationContributionProviderNGTest {
    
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
     * Test of isCompatibleWithGraph method, of class TextConversationContributionProvider.
     */
    @Test
    public void testIsCompatibleWithGraph() {
        System.out.println("isCompatibleWithGraph");
        
        final Schema schema = SchemaFactoryUtilities.getSchemaFactory(AnalyticSchemaFactory.ANALYTIC_SCHEMA_ID).createSchema();
        final StoreGraph graph1 = new StoreGraph(schema);
        final StoreGraph graph2 = new StoreGraph(schema);
        
        ContentConcept.TransactionAttribute.CONTENT.ensure(graph1);
        
        final TextConversationContributionProvider instance = new TextConversationContributionProvider();
        assertTrue(instance.isCompatibleWithGraph(graph1));
        assertFalse(instance.isCompatibleWithGraph(graph2));
    }

    /**
     * Test of createContribution method, of class TextConversationContributionProvider.
     */
    @Test
    public void testCreateContribution() {
        System.out.println("createContribution");
        
        final Schema schema = SchemaFactoryUtilities.getSchemaFactory(AnalyticSchemaFactory.ANALYTIC_SCHEMA_ID).createSchema();
        final StoreGraph graph = new StoreGraph(schema);
        
        final int vxId1 = graph.addVertex();
        final int vxId2 = graph.addVertex();
        
        final int tnId1 = graph.addTransaction(vxId1, vxId2, true);
        
        final int contentTransactionAttribute = ContentConcept.TransactionAttribute.CONTENT.ensure(graph);
        
        graph.setStringValue(contentTransactionAttribute, tnId1, "some content");
        
        final ConversationMessage message = new ConversationMessage(tnId1, vxId2, ConversationSide.RIGHT);
        
        final TextConversationContributionProvider instance = new TextConversationContributionProvider();
        instance.isCompatibleWithGraph(graph);
        
        final ConversationContribution result = instance.createContribution(graph, message);
        assertEquals(result, instance.new TextContribution(message, "some content"));
    }
}
