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

import io.spine.tools.core.jvm.ksp.gradle.Meta.autoServiceKspProcessor
import ksp.com.google.errorprone.annotations.OverridingMethodsMustInvokeSuper
import org.gradle.api.Plugin
import org.gradle.api.Project

/**
 * Configures a Gradle project to run [KSP](https://kotlinlang.org/docs/ksp-overview.html) with
 * a processor specified by the [mavenCoordinates] property.
 *
 * The plugin performs the following configuration steps:
 *
 * 1. Adds the [KSP Gradle Plugin](https://github.com/google/ksp) to the project
 *   if it is not added already.
 *
 * 2. Makes a KSP task depend on a `LaunchSpineCompiler` task for the same source set.
 *
 * 3. Adds the artifact specified by the [mavenCoordinates] property, the libraries
 *   specified by the [processorLibraries] property, and `AutoServiceKsp.processor`
 *   as the dependencies of the KSP configurations of the project.
 */
public abstract class KspBasedPlugin : Plugin<Project> {

    /**
     * The Maven coordinates of the plugin to be added to KSP configurations
     * in the project to which the plugin is applied.
     */
    protected abstract val mavenCoordinates: String

    /**
     * The Maven coordinates of the libraries that the processor needs in the KSP classpath
     * in addition to those which its artifact brings transitively.
     *
     * The libraries are added only to the KSP configurations, so they affect neither
     * the build classpath of the project, nor the classpath of the compiled code.
     */
    protected open val processorLibraries: List<String>
        get() = emptyList()

    @OverridingMethodsMustInvokeSuper
    override fun apply(project: Project) {
        project.pluginManager.apply(CommonKspSettingsPlugin::class.java)
        project.addPluginsToKspConfigurations()
    }

    private fun Project.addPluginsToKspConfigurations() {
        configurations
            .filter { it.name.startsWith(configurationNamePrefix) }
            .forEach { kspConfiguration ->
                val configName = kspConfiguration.name
                dependencies.run {
                    add(configName, mavenCoordinates)
                    processorLibraries.forEach { add(configName, it) }
                    add(configName, autoServiceKspProcessor.artifact.coordinates)
                }
            }
    }

    @Suppress("ConstPropertyName")
    protected companion object {

        /**
         * The prefix common to all KSP configurations of a project.
         */
        private const val configurationNamePrefix: String = "ksp"
    }
}
