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

import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.testfx.api.FxToolkit;
import static org.testng.Assert.assertEquals;
import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 *
 * @author antares
 */
public class EnhancedTextAreaNGTest {

    private static final Logger LOGGER = Logger.getLogger(EnhancedTextAreaNGTest.class.getName());
    
    @BeforeClass
    public static void setUpClass() throws Exception {
        if (!FxToolkit.isFXApplicationThreadRunning()) {
            FxToolkit.registerPrimaryStage();
        }
    }

    @AfterClass
    public static void tearDownClass() throws Exception {
        try {
            FxToolkit.cleanupStages();
        } catch (TimeoutException ex) {
            LOGGER.log(Level.WARNING, "FxToolkit timedout trying to cleanup stages", ex);
        }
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
     * Test of highlightText method, of class EnhancedTextArea. No text in text area.
     */
    @Test
    public void testHighlightTextNoText() {
        System.out.println("highlightTextNoText");
        
        final EnhancedTextArea instance = new EnhancedTextArea();
        assertEquals(instance.highlightText("search"), 0);
    }
    
    /**
     * Test of highlightText method, of class EnhancedTextArea.
     */
    @Test
    public void testHighlightText() {
        System.out.println("highlightText");
        
        final String text = "Search for a search string in the search text box, searching for results";
        
        final EnhancedTextArea instance = new EnhancedTextArea(text, null);
        // should capture the 2 "search" mentions as well as the capitalised "Search"
        // and the instance found at the beginning of "searching"
        assertEquals(instance.highlightText("search"), 4);
    }
}
