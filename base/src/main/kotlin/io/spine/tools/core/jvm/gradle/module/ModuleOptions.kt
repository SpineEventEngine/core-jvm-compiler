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
import io.spine.tools.core.jvm.gradle.TestLib
import io.spine.tools.gradle.project.sourceSets
import io.spine.tools.meta.LazyDependency
import io.spine.tools.meta.MavenArtifact
import javax.inject.Inject
import org.gradle.api.Project
import org.gradle.api.artifacts.ExternalDependency
import org.gradle.api.artifacts.ModuleDependency
import org.gradle.api.attributes.Category
import org.gradle.api.provider.Property
import org.gradle.api.tasks.SourceSet.MAIN_SOURCE_SET_NAME

/**
 * Options of a Spine-based project module.
 */
public abstract class ModuleOptions @Inject constructor(private val project: Project) {

    /**
     * The kind of the module, which selects the CoreJvm library and the test library
     * to add to the project.
     *
     * The default value is [ModuleKind.SERVER]. If the kind is set several times,
     * the last one is used.
     *
     * If the build script of the project declares a dependency on one of these libraries,
     * the declared version is used:
     *
     *  - A library declared in `implementation` or `api`, or, for the test library, also in
     *    `testImplementation`, is not added again. The declaration stays in its configuration,
     *    and may take the version from a BOM.
     *  - A library declared only in another configuration of a source set,
     *    such as `compileOnly`, is added with the version declared there, if any.
     *
     * Otherwise, the version is the one that the CoreJvm Gradle Plugin was built with.
     * Each library is looked up on its own: declaring the version of the library
     * does not change the version of the test library.
     *
     * A dependency on a variant of the library, such as its test fixtures or an artifact with
     * a classifier, is not a declaration of the library.
     *
     * The libraries are resolved from the Spine repositories, which the Spine root plugin
     * adds to the project. If the build ignores or prohibits project repositories
     * (the `PREFER_SETTINGS` and `FAIL_ON_PROJECT_REPOS` modes of Gradle), declare
     * the Spine repositories in the settings file.
     *
     * @see addLibraries
     */
    public val kind: Property<ModuleKind> =
        project.objects.property(ModuleKind::class.java).convention(ModuleKind.SERVER)

    /**
     * Tells if the libraries selected by the [kind] are added to the project.
     *
     * The default value is `true`.
     *
     * Turn this option off in a module that must not depend on the published CoreJvm,
     * such as a library that CoreJvm itself uses:
     *
     * ```kotlin
     * spine.coreJvm {
     *     protoModel()
     *     module.addLibraries = false
     * }
     * ```
     *
     * Neither the library nor the test library is added then.
     *
     * The code generated for the Protobuf types of such a module still compiles, unless
     * the types refer to those of CoreJvm. The CoreJvm Gradle Plugin applies the Validation
     * and Time Gradle plugins, which add `spine-validation-jvm-runtime` and `spine-time` to
     * the `implementation` configuration. Both libraries bring `spine-base` and the Protobuf
     * runtime as transitive dependencies.
     *
     * If the module does use CoreJvm types, such as `spine.core.UserId`, its build script must
     * add the dependency that provides them, for example, on another module of the same build.
     */
    public val addLibraries: Property<Boolean> =
        project.objects.property(Boolean::class.javaObjectType).convention(true)

    /**
     * Adds the libraries selected by the [kind] to the project,
     * unless [addLibraries] is turned off.
     *
     * Call this function when the project is evaluated, so that the options are final,
     * and the dependencies declared in the build script are known.
     */
    internal fun addDependencies() {
        if (!addLibraries.get()) {
            return
        }
        // The kind is absent if a build script discards the default value.
        val kind = kind.orNull ?: return
        when (kind) {
            ModuleKind.SERVER -> add(
                configuration = IMPLEMENTATION,
                library = CoreJvm.server,
                testLibrary = CoreJvm.serverTestLib
            )
            ModuleKind.CLIENT -> add(
                configuration = IMPLEMENTATION,
                library = CoreJvm.client,
                testLibrary = CoreJvm.clientTestLib
            )
            ModuleKind.PROTO_MODEL -> add(
                configuration = apiOrImplementation(),
                library = CoreJvm.core,
                testLibrary = TestLib.lib
            )
        }
    }

    private fun add(configuration: String, library: LazyDependency, testLibrary: LazyDependency) {
        // `implementation` extends `api`, so it tells what is available to the module
        // whichever of the two is the target.
        addIfMissing(configuration, library.artifact, availableIn = IMPLEMENTATION)
        addIfMissing(TEST_IMPLEMENTATION, testLibrary.artifact, availableIn = TEST_IMPLEMENTATION)
    }

    /**
     * Adds the [artifact] to the [configuration], unless the configuration
     * named [availableIn] has or inherits a declaration of the same library.
     *
     * If the library is declared for another classpath of the project, the version
     * declared there is used.
     */
    private fun addIfMissing(configuration: String, artifact: MavenArtifact, availableIn: String) {
        if (declarationsOf(artifact, availableIn).isNotEmpty()) {
            return
        }
        val version = findVersionInSourceSets(artifact) ?: artifact.version
        project.dependencies.add(configuration, "${artifact.group}:${artifact.name}:$version")
    }

    /**
     * Finds the version of the library declared for the classpaths of the source sets,
     * starting with the `main` one.
     *
     * Declarations without a version are skipped, because the BOM that provides it
     * may be unavailable in the configuration to which the library is added.
     * Dependencies on projects of the build are skipped too, because the version of a project
     * does not tell which published version to use.
     *
     * Other configurations, such as those of KSP, are not searched because they serve
     * the tools rather than the code of the project.
     */
    private fun findVersionInSourceSets(artifact: MavenArtifact): String? =
        project.sourceSets
            .sortedByDescending { it.name == MAIN_SOURCE_SET_NAME }
            .flatMap {
                listOf(it.compileClasspathConfigurationName, it.runtimeClasspathConfigurationName)
            }
            .flatMap { declarationsOf(artifact, it) }
            .filterIsInstance<ExternalDependency>()
            .firstNotNullOfOrNull { it.version?.ifEmpty { null } }

    /**
     * Obtains the dependencies on the library with the group and the name of the [artifact]
     * declared in the given [configuration] and the configurations it extends.
     *
     * Dependencies with the same group and name that do not bring the library itself are skipped.
     */
    private fun declarationsOf(
        artifact: MavenArtifact,
        configuration: String
    ): List<ModuleDependency> =
        project.configurations.getByName(configuration)
            .allDependencies
            .filterIsInstance<ModuleDependency>()
            .filter { it.group == artifact.group && it.name == artifact.name }
            .filterNot { it.isPlatform() || it.isVariant() }

    /**
     * Obtains the name of the configuration for a library with the types exposed by the module.
     *
     * The `java` plugin alone does not create the `api` configuration.
     * The `java-library` and Kotlin plugins do.
     */
    private fun apiOrImplementation(): String =
        if (project.configurations.findByName(API) != null) API else IMPLEMENTATION

    private companion object {
        const val API = "api"
        const val IMPLEMENTATION = "implementation"
        const val TEST_IMPLEMENTATION = "testImplementation"
    }
}

/**
 * Tells if this dependency imports a platform, which has only versions of other modules.
 */
private fun ModuleDependency.isPlatform(): Boolean {
    val category = attributes.getAttribute(Category.CATEGORY_ATTRIBUTE)?.name
    return category == Category.REGULAR_PLATFORM || category == Category.ENFORCED_PLATFORM
}

/**
 * Tells if this dependency is on a variant of the module, such as its test fixtures or
 * an artifact with a classifier, rather than on the module itself.
 */
private fun ModuleDependency.isVariant(): Boolean =
    artifacts.any { !it.classifier.isNullOrEmpty() } ||
            requestedCapabilities.any { it.group != group || it.name != name }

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
    CLIENT,

    /**
     * The module declares Protobuf types and utilities for them,
     * and is used by servers and clients alike.
     *
     * Such a module may contain:
     *
     *  - Generic types, such as those for time or money.
     *  - Types shared by several Bounded Contexts, such as common identifiers and value objects.
     *  - The API of one Bounded Context: its commands, events, rejections, identifiers,
     *    and view states. Keeping them apart from the server code lets the clients of
     *    the context use these types without depending on the server.
     *
     * The module depends on `CoreJvm.core` API, and its tests on `base-testlib`.
     * `CoreJvm.core` is added to the `api` configuration because its types, such as `UserId`,
     * may be a part of the API of the module. If the project does not have this configuration,
     * `implementation` is used. If the project declares the library in `implementation`,
     * the library stays there.
     */
    PROTO_MODEL
}
