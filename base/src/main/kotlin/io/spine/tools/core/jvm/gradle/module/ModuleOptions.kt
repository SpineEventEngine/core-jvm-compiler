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

package io.spine.tools.core.jvm.gradle.module

import io.spine.tools.core.jvm.gradle.CoreJvm
import javax.inject.Inject
import org.gradle.api.Project
import org.gradle.api.provider.Property
import org.gradle.kotlin.dsl.repositories

/**
 * Options of a Spine-based project module.
 */
public abstract class ModuleOptions @Inject constructor(private val project: Project) {

    /**
     * The kind of the module, which selects the CoreJvm library to add to
     * the `implementation` configuration, and the test library for `testImplementation`.
     *
     * There is no default value. If the kind is not set, no dependencies are added.
     */
    public val kind: Property<ModuleKind> = project.objects.property(ModuleKind::class.java)

    init {
        addRepositories()
        project.afterEvaluate {
            applyDependencies()
        }
    }

    private fun addRepositories() {
        project.repositories {
            ArtifactRegistry.releases()
            ArtifactRegistry.snapshots()
            mavenCentral()
        }
    }

    private fun applyDependencies() {
        val kind = kind.orNull ?: return
        val (library, testLibrary) = when (kind) {
            ModuleKind.SERVER -> CoreJvm.server to CoreJvm.serverTestLib
            ModuleKind.CLIENT -> CoreJvm.client to CoreJvm.clientTestLib
        }
        project.dependencies.run {
            add("implementation", library.artifact.coordinates)
            add("testImplementation", testLibrary.artifact.coordinates)
        }
    }
}

/**
 * A kind of module to which the CoreJvm Gradle Plugin is applied.
 */
public enum class ModuleKind {

    /**
     * The module depends on `CoreJvm.server` API, and its tests on `server-testlib`.
     */
    SERVER,

    /**
     * The module depends on `CoreJvm.client` API, and its tests on `client-testlib`.
     */
    CLIENT
}
