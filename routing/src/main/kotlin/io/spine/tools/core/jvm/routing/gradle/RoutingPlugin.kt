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

package io.spine.tools.core.jvm.routing.gradle

import io.spine.tools.core.jvm.gradle.CoreJvmCompiler
import io.spine.tools.core.jvm.ksp.gradle.KspBasedPlugin

/**
 * Applies the [module][Meta] to which this plugin belongs as
 * a plugin to KSP by calculating [mavenCoordinates].
 *
 * @see KspBasedPlugin
 */
public class RoutingPlugin : KspBasedPlugin() {

    /**
     * The Maven coordinates of the CoreJvm Gradle Plugin JAR — which carries
     * the KSP processors of this module — to be passed to the KSP Gradle plugin.
     */
    override val mavenCoordinates: String
        get() = CoreJvmCompiler.gradlePlugin(Meta.version).coordinates

    /**
     * The CoreJvm server of the version this module is built with.
     *
     * The check of receptors takes its rules and texts from the server. The Spine Compiler
     * API also brings a server to the KSP classpath, but of the version the Compiler is
     * built with. That version may be older than the check needs, and then the check is
     * turned off. With this dependency, Gradle selects the newer version.
     */
    override val processorLibraries: List<String>
        get() = listOf(Meta.server.artifact.coordinates)
}
