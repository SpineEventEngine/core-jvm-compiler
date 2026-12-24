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
import org.gradle.api.Project
import org.gradle.api.internal.project.ProjectInternal
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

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
