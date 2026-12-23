/*
 * Copyright 2026 CodeMatters, Lda.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under
 * the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
 * either express or implied. See the License for the specific language governing permissions
 * and limitations under the License.
 */

package io.spine.tools.core.jvm.gradle;

import org.gradle.api.Project;
import org.gradle.api.internal.project.ProjectInternal;

/**
 * Utilities for working with Gradle projects.
 */
public final class GradleProjects {

    /** Prevents instantiation of this utility class. */
    private GradleProjects() {
        // No-op.
    }

    /**
     * Forces evaluation of the given project by repeating
     * the call to {@link ProjectInternal#evaluate()} if an exception was thrown during
     * the first invocation.
     *
     * @see <a href="https://github.com/gradle/gradle/issues/20301">Gradle issue</a>
     */
    public static void evaluate(Project p) {
        var project = (ProjectInternal) p;
        try {
            project.evaluate();
        } catch (Throwable ignored) {
            project.evaluate();
        }
    }
}
