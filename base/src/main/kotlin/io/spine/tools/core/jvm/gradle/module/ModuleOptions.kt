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

/**
 * Options of a Spine-based project module.
 */
public abstract class ModuleOptions @Inject constructor(private val project: Project) {

    /**
     * The kind of the module, which selects the CoreJvm library to add to
     * the `implementation` configuration, and the test library for `testImplementation`.
     *
     * The default value is [ModuleKind.SERVER]. If the kind is set several times,
     * the last one is used.
     *
     * The version of the libraries is the one that the CoreJvm Gradle Plugin was built with.
     * To move to a newer version of CoreJvm, use a newer version of the plugin.
     *
     * The libraries are resolved from the Spine repositories, which the Spine root plugin
     * adds to the project. If the build ignores or prohibits project repositories
     * (the `PREFER_SETTINGS` and `FAIL_ON_PROJECT_REPOS` modes of Gradle), declare
     * the Spine repositories in the settings file.
     *
     * ## Adding no CoreJvm libraries
     *
     * A module that must not depend on CoreJvm, such as a library that CoreJvm itself uses,
     * can discard the default value:
     *
     * ```kotlin
     * spine.coreJvm.module.kind.unsetConvention()
     * ```
     *
     * The code generated for the Protobuf types of such a module still compiles because
     * the CoreJvm Gradle Plugin applies the Validation and Time Gradle plugins.
     * They add `spine-validation-jvm-runtime` and `spine-time` to the `implementation`
     * configuration. Both libraries bring `spine-base` and the Protobuf runtime as
     * transitive dependencies.
     */
    public val kind: Property<ModuleKind> =
        project.objects.property(ModuleKind::class.java).convention(ModuleKind.SERVER)

    /**
     * Adds the libraries selected by the [kind] to the project.
     *
     * Call this function when the project is evaluated, and the [kind] is final.
     */
    internal fun addDependencies() {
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
