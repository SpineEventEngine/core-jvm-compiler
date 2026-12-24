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

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.spine.tools.core.jvm.gradle.CoreJvm
import io.spine.tools.core.jvm.gradle.CoreJvmOptions
import io.spine.tools.core.jvm.gradle.TestLib
import io.spine.tools.core.jvm.gradle.given.createCoreJvmOptions
import io.spine.tools.core.jvm.gradle.given.newProject
import io.spine.tools.gradle.project.sourceSets
import io.spine.tools.meta.LazyDependency
import org.gradle.api.Project
import org.gradle.api.artifacts.ModuleDependency
import org.gradle.api.internal.project.ProjectInternal
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.ValueSource

@DisplayName("`ModuleOptions` should")
internal class ModuleOptionsSpec {

    private lateinit var project: Project
    private lateinit var options: CoreJvmOptions

    @BeforeEach
    fun createOptions() {
        project = newProject()
        // The configurations must exist when the dependencies are added
        // on project evaluation.
        project.pluginManager.apply("java")
        options = project.createCoreJvmOptions()
        options.injectProject(project)
    }

    @Test
    fun `use the 'SERVER' module kind by default`() {
        options.module.kind.get() shouldBe ModuleKind.SERVER
    }

    @Test
    fun `add the server and its test library if 'module' is not accessed`() {
        (project as ProjectInternal).evaluate()
        dependenciesOf("implementation") shouldContainExactly
                listOf(CoreJvm.server.artifact.coordinates)
        dependenciesOf("testImplementation") shouldContainExactly
                listOf(CoreJvm.serverTestLib.artifact.coordinates)
    }

    @Test
    fun `add no dependencies if the default module kind is discarded`() {
        options.module.kind.unsetConvention()
        (project as ProjectInternal).evaluate()
        dependenciesOf("implementation").shouldBeEmpty()
        dependenciesOf("testImplementation").shouldBeEmpty()
    }

    @Test
    fun `add no repositories to the project`() {
        val before = project.repositories.toList()
        options.module.kind.set(ModuleKind.SERVER)
        (project as ProjectInternal).evaluate()
        project.repositories.toList() shouldContainExactly before
    }

    @Test
    fun `allow changing the module kind`() {
        options.module.kind.set(ModuleKind.CLIENT)
        options.module.kind.get() shouldBe ModuleKind.CLIENT
    }

    @Test
    fun `allow changing the module kind via the 'module' action`() {
        options.module {
            it.kind.set(ModuleKind.CLIENT)
        }
        options.module.kind.get() shouldBe ModuleKind.CLIENT
    }

    @Test
    fun `set the 'SERVER' module kind via the 'server' shortcut`() {
        // The default kind is `SERVER`, so start with another one.
        options.module.kind.set(ModuleKind.CLIENT)
        options.server()
        options.module.kind.get() shouldBe ModuleKind.SERVER
    }

    @Test
    fun `set the 'CLIENT' module kind via the 'client' shortcut`() {
        options.client()
        options.module.kind.get() shouldBe ModuleKind.CLIENT
    }

    @Test
    fun `add only the client libraries if 'client' is called after 'server'`() {
        options.server()
        options.client()
        (project as ProjectInternal).evaluate()
        dependenciesOf("implementation") shouldContainExactly
                listOf(CoreJvm.client.artifact.coordinates)
        dependenciesOf("testImplementation") shouldContainExactly
                listOf(CoreJvm.clientTestLib.artifact.coordinates)
    }

    @Test
    fun `add only the server libraries if 'server' is called after 'client'`() {
        options.client()
        options.server()
        (project as ProjectInternal).evaluate()
        dependenciesOf("implementation") shouldContainExactly
                listOf(CoreJvm.server.artifact.coordinates)
        dependenciesOf("testImplementation") shouldContainExactly
                listOf(CoreJvm.serverTestLib.artifact.coordinates)
    }

    @Test
    fun `add the server and its test library for the 'SERVER' module kind`() {
        options.module.kind.set(ModuleKind.SERVER)
        (project as ProjectInternal).evaluate()
        dependenciesOf("implementation") shouldContain CoreJvm.server.artifact.coordinates
        dependenciesOf("testImplementation") shouldContainExactly
                listOf(CoreJvm.serverTestLib.artifact.coordinates)
    }

    @Test
    fun `add the client and its test library for the 'CLIENT' module kind`() {
        options.module.kind.set(ModuleKind.CLIENT)
        (project as ProjectInternal).evaluate()
        dependenciesOf("implementation") shouldContain CoreJvm.client.artifact.coordinates
        dependenciesOf("testImplementation") shouldContainExactly
                listOf(CoreJvm.clientTestLib.artifact.coordinates)
    }

    @Test
    fun `set the 'PROTO_MODEL' module kind via the 'protoModel' shortcut`() {
        options.protoModel()
        options.module.kind.get() shouldBe ModuleKind.PROTO_MODEL
    }

    @Test
    fun `add the core library to 'api' for the 'PROTO_MODEL' module kind`() {
        project.pluginManager.apply("java-library")
        options.protoModel()
        (project as ProjectInternal).evaluate()
        dependenciesOf("api") shouldContainExactly
                listOf(CoreJvm.core.artifact.coordinates)
        dependenciesOf("implementation").shouldBeEmpty()
        dependenciesOf("testImplementation") shouldContainExactly
                listOf(TestLib.lib.artifact.coordinates)
    }

    @Test
    fun `add the core library to 'implementation' if there is no 'api' configuration`() {
        options.protoModel()
        (project as ProjectInternal).evaluate()
        dependenciesOf("implementation") shouldContainExactly
                listOf(CoreJvm.core.artifact.coordinates)
        dependenciesOf("testImplementation") shouldContainExactly
                listOf(TestLib.lib.artifact.coordinates)
    }

    @ParameterizedTest
    @EnumSource(ModuleKind::class)
    fun `add no dependencies if adding libraries is turned off`(kind: ModuleKind) {
        project.pluginManager.apply("java-library")
        options.module.kind.set(kind)
        options.module.addLibraries.set(false)
        (project as ProjectInternal).evaluate()
        listOf("api", "implementation", "testImplementation").forEach {
            dependenciesOf(it).shouldBeEmpty()
        }
    }

    @ParameterizedTest
    @EnumSource(ModuleKind::class)
    fun `use the libraries declared by the project`(kind: ModuleKind) {
        project.pluginManager.apply("java-library")
        val (library, testLibrary) = librariesOf(kind)
        val configuration = if (kind == ModuleKind.PROTO_MODEL) "api" else "implementation"
        options.module.kind.set(kind)
        declare(configuration, library.ownVersion())
        declare("testImplementation", testLibrary.ownVersion())
        (project as ProjectInternal).evaluate()
        dependenciesOf(configuration) shouldContainExactly listOf(library.ownVersion())
        dependenciesOf("testImplementation") shouldContainExactly listOf(testLibrary.ownVersion())
    }

    @Test
    fun `not repeat the library declared in 'api'`() {
        project.pluginManager.apply("java-library")
        declare("api", CoreJvm.server.ownVersion())
        (project as ProjectInternal).evaluate()
        dependenciesOf("api") shouldContainExactly listOf(CoreJvm.server.ownVersion())
        dependenciesOf("implementation").shouldBeEmpty()
    }

    @Test
    fun `not move the core library declared in 'implementation' to 'api'`() {
        project.pluginManager.apply("java-library")
        options.protoModel()
        declare("implementation", CoreJvm.core.ownVersion())
        (project as ProjectInternal).evaluate()
        dependenciesOf("api").shouldBeEmpty()
        dependenciesOf("implementation") shouldContainExactly listOf(CoreJvm.core.ownVersion())
    }

    @Test
    fun `keep the declaration without a version`() {
        declare("implementation", CoreJvm.server.module())
        (project as ProjectInternal).evaluate()
        dependenciesOf("implementation") shouldContainExactly
                listOf("${CoreJvm.server.module()}:null")
    }

    @Test
    fun `prefer the declaration in the target configuration`() {
        declare("compileOnly", CoreJvm.server.ownVersion("1.0.0"))
        declare("implementation", CoreJvm.server.ownVersion("2.0.0"))
        (project as ProjectInternal).evaluate()
        dependenciesOf("implementation") shouldContainExactly
                listOf(CoreJvm.server.ownVersion("2.0.0"))
    }

    @ParameterizedTest
    @ValueSource(strings = ["compileOnly", "runtimeOnly", "testImplementation"])
    fun `reuse the version declared in another configuration`(configuration: String) {
        declare(configuration, CoreJvm.server.ownVersion())
        (project as ProjectInternal).evaluate()
        dependenciesOf("implementation") shouldContainExactly
                listOf(CoreJvm.server.ownVersion())
    }

    @Test
    fun `prefer the version of the 'main' source set to those of others`() {
        // The name comes before `main` in alphabetical order.
        project.sourceSets.create("integrationTest")
        declare("integrationTestImplementation", CoreJvm.server.ownVersion("1.0.0"))
        declare("compileOnly", CoreJvm.server.ownVersion("2.0.0"))
        (project as ProjectInternal).evaluate()
        dependenciesOf("implementation") shouldContainExactly
                listOf(CoreJvm.server.ownVersion("2.0.0"))
    }

    @ParameterizedTest
    @ValueSource(strings = ["compileOnly", "runtimeOnly", "testImplementation"])
    fun `not reuse a declaration without a version`(configuration: String) {
        declare(configuration, CoreJvm.server.module())
        (project as ProjectInternal).evaluate()
        dependenciesOf("implementation") shouldContainExactly
                listOf(CoreJvm.server.artifact.coordinates)
    }

    @Test
    fun `find a declared version behind a declaration without one`() {
        declare("compileOnly", CoreJvm.server.module())
        declare("testImplementation", CoreJvm.server.ownVersion())
        (project as ProjectInternal).evaluate()
        dependenciesOf("implementation") shouldContainExactly
                listOf(CoreJvm.server.ownVersion())
    }

    @ParameterizedTest
    @ValueSource(strings = ["implementation", "testImplementation"])
    fun `not take a variant for the library`(configuration: String) {
        declare(configuration, CoreJvm.server.ownVersion() + ":test")
        val fixtures = project.dependencies.testFixtures(CoreJvm.server.ownVersion())
        project.dependencies.add(configuration, fixtures)
        (project as ProjectInternal).evaluate()
        dependenciesOf("implementation") shouldContain CoreJvm.server.artifact.coordinates
    }

    @Test
    fun `not take a platform for the library`() {
        val dependencies = project.dependencies
        val notation = CoreJvm.server.ownVersion()
        dependencies.add("implementation", dependencies.platform(notation))
        dependencies.add("implementation", dependencies.enforcedPlatform(notation))
        (project as ProjectInternal).evaluate()
        dependenciesOf("implementation") shouldContain CoreJvm.server.artifact.coordinates
    }

    @Test
    fun `accept a declaration requesting the capability of the library itself`() {
        val dependency = project.dependencies.create(CoreJvm.server.ownVersion())
        (dependency as ModuleDependency).capabilities {
            it.requireCapability(CoreJvm.server.module())
        }
        project.dependencies.add("implementation", dependency)
        (project as ProjectInternal).evaluate()
        dependenciesOf("implementation") shouldContainExactly
                listOf(CoreJvm.server.ownVersion())
    }

    @Test
    fun `accept a declaration with the extension of the artifact`() {
        declare("implementation", CoreJvm.server.ownVersion() + "@jar")
        (project as ProjectInternal).evaluate()
        dependenciesOf("implementation") shouldContainExactly
                listOf(CoreJvm.server.ownVersion())
    }

    @Test
    fun `not use the version of a project of the same build`() {
        project.dependencies.add("compileOnly", createServerProject())
        (project as ProjectInternal).evaluate()
        dependenciesOf("implementation") shouldContainExactly
                listOf(CoreJvm.server.artifact.coordinates)
    }

    @Test
    fun `accept a project of the same build as the library`() {
        project.dependencies.add("implementation", createServerProject())
        (project as ProjectInternal).evaluate()
        dependenciesOf("implementation") shouldContainExactly
                listOf("${CoreJvm.server.module()}:unspecified")
    }

    /**
     * Creates a subproject with the group and the name of the CoreJvm server, and no version.
     */
    private fun createServerProject(): Project {
        val server = CoreJvm.server.artifact
        return ProjectBuilder.builder()
            .withParent(project)
            .withName(server.name)
            .build()
            .also { it.group = server.group }
    }

    @Test
    fun `ignore the libraries in the configurations of tools`() {
        project.configurations.create("ksp")
        declare("ksp", CoreJvm.server.ownVersion())
        (project as ProjectInternal).evaluate()
        dependenciesOf("implementation") shouldContainExactly
                listOf(CoreJvm.server.artifact.coordinates)
    }

    private fun declare(configuration: String, notation: String) {
        project.dependencies.add(configuration, notation)
    }

    /**
     * Obtains Maven coordinates of the dependencies added to
     * the given [configuration] of the [project].
     */
    private fun dependenciesOf(configuration: String): List<String> =
        project.configurations
            .getByName(configuration)
            .dependencies
            .map { "${it.group}:${it.name}:${it.version}" }
}

/**
 * Obtains the library and the test library which a module of the given [kind] gets.
 */
private fun librariesOf(kind: ModuleKind): Pair<LazyDependency, LazyDependency> = when (kind) {
    ModuleKind.SERVER -> CoreJvm.server to CoreJvm.serverTestLib
    ModuleKind.CLIENT -> CoreJvm.client to CoreJvm.clientTestLib
    ModuleKind.PROTO_MODEL -> CoreJvm.core to TestLib.lib
}

/**
 * Obtains the group and the name of this dependency.
 */
private fun LazyDependency.module(): String = "${artifact.group}:${artifact.name}"

/**
 * Obtains the coordinates of this dependency with a version that a project declares.
 */
private fun LazyDependency.ownVersion(version: String = "1.2.3"): String = "${module()}:$version"
