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
package au.gov.asd.tac.constellation.views.conversationview.components;

import au.gov.asd.tac.constellation.views.conversationview.ConversationContribution;
import au.gov.asd.tac.constellation.views.conversationview.ConversationContributionProvider;
import au.gov.asd.tac.constellation.views.conversationview.ConversationSide;
import java.util.Set;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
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
public class ConversationMessageNGTest {
    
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
     * Test of filterContributions method, of class ConversationMessage. No hidden providers
     */
    @Test
    public void testFilterContributionsNoHidden() {
        System.out.println("filterContributionsNoHidden");
        
        final ConversationContribution contribution1 = mock(ConversationContribution.class);
        final ConversationContribution contribution2 = mock(ConversationContribution.class);
        
        final ConversationMessage instance = new ConversationMessage(0, 1, ConversationSide.LEFT);
        instance.addContribution(contribution1);
        instance.addContribution(contribution2);
        
        assertEquals(instance.getVisibleContributions().size(), 0);
        instance.filterContributions(null);
        
        assertEquals(instance.getVisibleContributions().size(), 2);
        assertEquals(instance.getVisibleContributions(), instance.getAllContributions());
    }
    
    /**
     * Test of filterContributions method, of class ConversationMessage.
     */
    @Test
    public void testFilterContributions() {
        System.out.println("filterContributions");
        
        final ConversationContribution contribution1 = mock(ConversationContribution.class);
        final ConversationContribution contribution2 = mock(ConversationContribution.class);
        
        final ConversationContributionProvider contributionProvider1 = mock(ConversationContributionProvider.class);
        final ConversationContributionProvider contributionProvider2 = mock(ConversationContributionProvider.class);
        
        when(contribution1.getProvider()).thenReturn(contributionProvider1);
        when(contribution2.getProvider()).thenReturn(contributionProvider2);
        
        when(contributionProvider1.getName()).thenReturn("Provider 1");
        when(contributionProvider2.getName()).thenReturn("Provider 2");
        
        final ConversationMessage instance = new ConversationMessage(0, 1, ConversationSide.LEFT);
        instance.addContribution(contribution1);
        instance.addContribution(contribution2);
        
        final Set<String> hiddenProviders = Set.of("Provider 1");
        
        assertEquals(instance.getVisibleContributions().size(), 0);
        instance.filterContributions(hiddenProviders);
        
        assertEquals(instance.getVisibleContributions().size(), 1);
        assertEquals(instance.getVisibleContributions().get(0), contribution2);
    }
    
    /**
     * Test of addContribution method, of class ConversationMessage.
     */
    @Test
    public void testAddContribution() {
        System.out.println("addContribution");
        
        final ConversationContribution contribution1 = mock(ConversationContribution.class);
        final ConversationContribution contribution2 = mock(ConversationContribution.class);
        
        final ConversationMessage instance = new ConversationMessage(0, 1, ConversationSide.LEFT);
        
        assertEquals(instance.getAllContributions().size(), 0);
        instance.addContribution(contribution1);
        assertEquals(instance.getAllContributions().size(), 1);
        instance.addContribution(contribution2);
        assertEquals(instance.getAllContributions().size(), 2);
    }

    /**
     * Test of clearAllContributions method, of class ConversationMessage.
     */
    @Test
    public void testClearAllContributions() {
        System.out.println("clearAllContributions");
        
        final ConversationContribution contribution1 = mock(ConversationContribution.class);
        final ConversationContribution contribution2 = mock(ConversationContribution.class);
        
        final ConversationMessage instance = new ConversationMessage(0, 1, ConversationSide.LEFT);
        
        instance.addContribution(contribution1);
        instance.addContribution(contribution2);
        assertEquals(instance.getAllContributions().size(), 2);
        
        instance.clearAllContributions();
        assertEquals(instance.getAllContributions().size(), 0);
    }
    
    /**
     * Test of equals method, of class ConversationMessage.
     */
    @Test
    public void testEquals() {
        System.out.println("equals");
        
        final ConversationMessage instance = new ConversationMessage(0, 1, ConversationSide.LEFT);
        final ConversationMessage instance2 = new ConversationMessage(1, 1, ConversationSide.LEFT);
        final ConversationMessage instance3 = new ConversationMessage(0, 2, ConversationSide.LEFT);
        final ConversationMessage instance4 = new ConversationMessage(0, 1, ConversationSide.RIGHT);
        final ConversationMessage instance5 = new ConversationMessage(0, 1, ConversationSide.LEFT);
        
        assertFalse(instance.equals(instance2));
        assertFalse(instance.equals(instance3));
        assertFalse(instance.equals(instance4));
        assertTrue(instance.equals(instance5));
    }
}
