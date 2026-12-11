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
package au.gov.asd.tac.constellation.views.conversationview.state;

import au.gov.asd.tac.constellation.graph.GraphElementType;
import au.gov.asd.tac.constellation.graph.schema.SchemaFactory;
import au.gov.asd.tac.constellation.graph.schema.SchemaFactoryUtilities;
import au.gov.asd.tac.constellation.graph.schema.attribute.SchemaAttribute;
import au.gov.asd.tac.constellation.graph.schema.visual.VisualSchemaFactory;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import static org.testng.Assert.assertEquals;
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
public class ConversationViewConceptNGTest {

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
     * Test whether all the attributes of ConversationViewConcept are registered in the Visual Schema
     */
    @Test
    public void testConversationViewAttributesRegistered() {
        System.out.println("conversationViewAttributesRegistered");
        
        final SchemaFactory schemaFactory = SchemaFactoryUtilities.getSchemaFactory(VisualSchemaFactory.VISUAL_SCHEMA_ID);
        
        final List<SchemaAttribute> registeredAttributes = new ArrayList<>();
        for (final Map<String, SchemaAttribute> graphElementAttributes : schemaFactory.getRegisteredAttributes().values()) {
            registeredAttributes.addAll(graphElementAttributes.values());
        }

        final ConversationViewConcept instance = new ConversationViewConcept();
        final Collection<SchemaAttribute> conversationViewAttributes = instance.getSchemaAttributes();
        
        for (final SchemaAttribute visualAttribute : conversationViewAttributes) {
            assertTrue(registeredAttributes.contains(visualAttribute));
        }
    }
    
    /**
     * Test to check whether all attributes in ConversationViewConcept have been added to 
     * the collection of schema attributes for the concept
     */
    @Test
    public void testAttributesCorrectlyAdded() {
        System.out.println("attributesCorrectlyAdded");
        
        final ConversationViewConcept instance = new ConversationViewConcept();
        final Collection<SchemaAttribute> conversationViewAttributes = instance.getSchemaAttributes();
        
        final List<SchemaAttribute> metaAttributes = getElementTypeSpecificAttributes(conversationViewAttributes, GraphElementType.META);
        
        final int metaAttributeCount = getAttributeCount(ConversationViewConcept.MetaAttribute.class);
        
        // ensure that all created attributes have been added to the schema attributes collection
        assertEquals(metaAttributes.size(), metaAttributeCount);
    }
    
    private int getAttributeCount(final Class<?> attributeClass) {
        int attributeCount = 0;
        for (final Field attribute : attributeClass.getDeclaredFields()) {
            if (attribute.getType() == SchemaAttribute.class) {
                attributeCount++;
            }
        }
        return attributeCount;
    }
    
    private List<SchemaAttribute> getElementTypeSpecificAttributes(final Collection<SchemaAttribute> attributes, 
            final GraphElementType graphElementType) {
        return attributes.stream()
                .filter(attribute -> attribute.getElementType() == graphElementType)
                .collect(Collectors.toUnmodifiableList());
    }
}
