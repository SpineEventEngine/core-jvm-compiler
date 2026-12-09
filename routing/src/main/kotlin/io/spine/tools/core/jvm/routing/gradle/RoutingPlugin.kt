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
import io.spine.tools.meta.ArtifactMeta
import io.spine.tools.meta.Module
import io.spine.tools.core.jvm.gradle.SPINE_TOOLS_GROUP

/**
 * Applies the [module][thisModule] to which this plugin belongs as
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
        get() = CoreJvmCompiler.gradlePlugin(meta.version).coordinates

    private companion object {

        /**
         * The Maven module to which this class belongs.
         */
        private val thisModule = Module(SPINE_TOOLS_GROUP, "core-jvm-routing")

        /**
         * The metadata of [thisModule] loaded from resources.
         *
         * The resource is created by `io.spine.artifact-meta` Gradle
         * plugin applied to the project.
         */
        private val meta by lazy {
            ArtifactMeta.loadFromResource(thisModule, this::class.java)
        }
    }
}
