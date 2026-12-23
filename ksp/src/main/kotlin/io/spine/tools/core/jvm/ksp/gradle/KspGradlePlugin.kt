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

package io.spine.tools.core.jvm.ksp.gradle

import java.nio.file.Path
import org.gradle.api.Project

/**
 * The coordinates and utilities for working with Kotlin Symbol Processing Gradle Plugin.
 *
 * @see <a href="https://github.com/google/ksp">KSP GitHub repository</a>
 */
@Suppress("ConstPropertyName")
internal object KspGradlePlugin {

    /**
     * The ID of the Gradle plugin.
     */
    const val id: String = "com.google.devtools.ksp"

    /**
     * Returns the path to the directory where KSP generates sources for the given [project].
     */
    fun defaultTargetDirectory(project: Project): Path {
        val generatedDir = project.layout.buildDirectory.dir("generated")
        return generatedDir.get().asFile.toPath()
    }

    /**
     * The Maven group of the KSP tools.
     */
    private const val group = "com.google.devtools.ksp"

    /**
     * The Maven reference to the plugin module
     */
    const val module: String = "$group:symbol-processing-gradle-plugin"
}
