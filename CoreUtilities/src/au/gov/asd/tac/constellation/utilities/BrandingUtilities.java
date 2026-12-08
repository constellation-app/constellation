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
package au.gov.asd.tac.constellation.utilities;

/**
 * Branding Utilities
 *
 * @author arcturus
 */
public class BrandingUtilities {

    public static final String APPLICATION_NAME = "Constellation";

    private static volatile String applicationVersion = null;

    /**
     * Get the version of the running application, as set at startup (e.g. "v3.5.0"), or null if it has not been set.
     * Development builds report "(under development)".
     *
     * @return The application version, or null.
     */
    public static String getApplicationVersion() {
        return applicationVersion;
    }

    /**
     * Set the version of the running application. Called once at startup.
     *
     * @param version The application version.
     */
    public static void setApplicationVersion(final String version) {
        applicationVersion = version;
    }
    
    private BrandingUtilities() {
        throw new IllegalStateException("Utility class");
    }
}
