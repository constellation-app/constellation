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
package au.gov.asd.tac.constellation.plugins.text;

import au.gov.asd.tac.constellation.plugins.PluginInteraction;
import au.gov.asd.tac.constellation.plugins.PluginNotificationLevel;
import au.gov.asd.tac.constellation.plugins.parameters.PluginParameter;
import au.gov.asd.tac.constellation.plugins.parameters.PluginParameters;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * A text implementation of {@link PluginInteraction}
 * <p>
 * TODO: This class was created primarily to assist with unit testing but usaged
 * of this should be replaced with a mock of the DefaultPluginInteraction class
 * instead. Most of this class however can be useful for a headless version of
 * Constellation.
 * </p>
 *
 * @author arcturus
 */
public class TextPluginInteraction implements PluginInteraction {

    private static final Logger LOGGER = Logger.getLogger(TextPluginInteraction.class.getName());

    private static final String NOT_SUPPORTED = "Not supported yet.";

    private String currentMessage;

    @Override
    public boolean isInteractive() {
        return false;
    }

    @Override
    public void setBusy(final String graphId, final boolean busy) {
        throw new UnsupportedOperationException(NOT_SUPPORTED); //To change body of generated methods, choose Tools | Templates.
    }

    @Override
    public String getCurrentMessage() {
        return currentMessage;
    }

    @Override
    public void setProgress(final int currentStep, final int totalSteps, final String message, final boolean cancellable) throws InterruptedException {
        currentMessage = message;
        LOGGER.log(Level.INFO, "currentStep={0} totalSteps={1} message={2}", new Object[]{currentStep, totalSteps, message});
    }
    
    @Override
    public void setProgress(final int currentStep, final int totalSteps, final String message, final boolean cancellable, final PluginParameters parameters) throws InterruptedException {
        currentMessage = message;
        final Map<String, PluginParameter<?>> params = parameters != null ? parameters.getParameters() : new HashMap<>();
        LOGGER.log(Level.INFO, "currentStep={0} totalSteps={1} message={2} parameters={3}", new Object[]{currentStep, totalSteps, message, params.toString()});
    }
    
    @Override
    public void setProgress(final int currentStep, final int totalSteps, final boolean cancellable) throws InterruptedException {
        LOGGER.log(Level.INFO, "currentStep={0} totalSteps={1}", new Object[]{currentStep, totalSteps});
    }
    
    @Override
    public void setExecutionStage(final int currentStep, final int totalSteps, final String runningState, final String message, final boolean cancellable) throws InterruptedException {
        setProgress(currentStep, totalSteps, message, cancellable);
    }

    @Override
    public void notify(final PluginNotificationLevel level, final String message) {
        currentMessage = message;
        LOGGER.log(Level.INFO, "level={0} message={1}", new Object[]{level, message});
    }

    @Override
    public boolean confirm(final String message) {
        throw new UnsupportedOperationException(NOT_SUPPORTED); //To change body of generated methods, choose Tools | Templates.
    }
     
    @Override
    public boolean prompt(final String promptName, final PluginParameters parameters, final String helpID) {
        throw new UnsupportedOperationException(NOT_SUPPORTED); //To change body of generated methods, choose Tools | Templates.
    }

    @Override
    public boolean prompt(final String promptName, final PluginParameters parameters, final String disclaimer, final String helpID) {
        throw new UnsupportedOperationException(NOT_SUPPORTED); //To change body of generated methods, choose Tools | Templates.
    }

    @Override
    public void setProgress(final int currentStep, final int totalSteps, final String message, final boolean cancellable, final PluginParameters parameters, final int selected) throws InterruptedException {
        currentMessage = message;
        final Map<String, PluginParameter<?>> params = parameters != null ? parameters.getParameters() : new HashMap<>();
        LOGGER.log(Level.INFO, "currentStep={0} totalSteps={1} message={2} parameters={3} selected={4}", new Object[]{currentStep, totalSteps, message, params.toString(), selected});
    }

    @Override
    public void setProgressTimestamp(boolean addTimestamp) throws InterruptedException {
        final SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'");
        final Date date = new Date();
        final String dateString = format.format(date);
        LOGGER.log(Level.INFO, "time={0}", dateString);
    }

}
