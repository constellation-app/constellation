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

import au.gov.asd.tac.constellation.graph.StoreGraph;
import au.gov.asd.tac.constellation.graph.schema.Schema;
import au.gov.asd.tac.constellation.graph.schema.SchemaFactoryUtilities;
import au.gov.asd.tac.constellation.graph.schema.analytic.AnalyticSchemaFactory;
import au.gov.asd.tac.constellation.graph.schema.analytic.concept.ContentConcept;
import java.util.List;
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
public class ConversationContributionProviderNGTest {
    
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
     * Test of getProviders method, of class ConversationContributionProvider.
     */
    @Test
    public void testGetProviders() {
        System.out.println("getProviders");
        
        final List<ConversationContributionProvider> result = ConversationContributionProvider.getProviders();
        // can't be assured what the size of the list returned will be, since as a Lookup, different environments may have different providers available
        // that said, we can reasonably assume that Text and Translation should be there since they are in Core
        assertTrue(result.stream().anyMatch(provider -> provider instanceof TextConversationContributionProvider));
        assertTrue(result.stream().anyMatch(provider -> provider instanceof TranslationConversationContributionProvider));
    }

    /**
     * Test of getCompatibleProviders method, of class ConversationContributionProvider.
     */
    @Test
    public void testGetCompatibleProviders() {
        System.out.println("getCompatibleProviders");
        
        final Schema schema = SchemaFactoryUtilities.getSchemaFactory(AnalyticSchemaFactory.ANALYTIC_SCHEMA_ID).createSchema();
        final StoreGraph graph = new StoreGraph(schema);
        
        ContentConcept.TransactionAttribute.CONTENT_TRANSLATED.ensure(graph);
        
        final List<ConversationContributionProvider> result = ConversationContributionProvider.getCompatibleProviders(graph);
        // can't be assured what the size of the list returned will be, since as a Lookup, different environments may have different providers available
        // that said, we can reasonably assume that Text and Translation should be there since they are in Core
        assertFalse(result.stream().anyMatch(provider -> provider instanceof TextConversationContributionProvider));
        assertTrue(result.stream().anyMatch(provider -> provider instanceof TranslationConversationContributionProvider));
    }
}
