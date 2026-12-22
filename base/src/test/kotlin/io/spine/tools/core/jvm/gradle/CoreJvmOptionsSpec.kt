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

package io.spine.tools.core.jvm.gradle

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotBeEmpty
import io.spine.annotation.Beta
import io.spine.annotation.Experimental
import io.spine.annotation.Internal
import io.spine.annotation.SPI
import io.spine.tools.compiler.jvm.style.javaCodeStyleDefaults
import io.spine.tools.core.jvm.gradle.given.createCoreJvmOptions
import io.spine.tools.core.jvm.gradle.given.newProject
import org.gradle.api.Project
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("`CoreJvmOptions` should")
internal class CoreJvmOptionsSpec {

    private lateinit var options: CoreJvmOptions

    @BeforeEach
    fun createOptions() {
        val project = newProject()
        options = project.createCoreJvmOptions()
        options.injectProject(project)
    }

    @Test
    fun `provide the extension name`() {
        CoreJvmOptions.NAME shouldBe "coreJvm"
        CoreJvmOptions.name() shouldBe CoreJvmOptions.NAME
    }

    @Test
    fun `obtain default paths of a project`() {
        val project = newProject()
        CoreJvmOptions.def(project).path() shouldBe project.projectDir.toPath()
    }

    @Test
    fun `use the default Java code style`() {
        options.style.get() shouldBe javaCodeStyleDefaults()
    }

    @Test
    fun `expose compiler settings after project injection`() {
        options.compiler.shouldNotBeNull()
        var configured = false
        options.compiler {
            configured = true
        }
        configured shouldBe true
    }

    @Nested inner class
    `configure annotation settings` {

        @Test
        fun `using standard annotation types by default`() {
            val types = options.annotation.types
            types.experimental.get() shouldBe Experimental::class.java.canonicalName
            types.beta.get() shouldBe Beta::class.java.canonicalName
            types.spi.get() shouldBe SPI::class.java.canonicalName
            types.internal.get() shouldBe Internal::class.java.canonicalName
        }

        @Test
        fun `via the 'annotation' action`() {
            options.annotation {
                it.internalClassPatterns.set(listOf(".*Internal.*"))
            }
            options.annotation.internalClassPatterns.get() shouldBe listOf(".*Internal.*")
        }

        @Test
        fun `via the 'generateAnnotations' action`() {
            options.generateAnnotations {
                it.internalMethodNames.set(listOf("getValue"))
            }
            options.annotation.internalMethodNames.get() shouldBe listOf("getValue")
        }

        @Test
        fun `via the 'types' action`() {
            options.annotation.types {
                it.internal.set("custom.Internal")
            }
            options.annotation.types.internal.get() shouldBe "custom.Internal"
        }
    }

    @Nested inner class
    `add dependencies on the CoreJvm library` {

        private lateinit var project: Project

        @BeforeEach
        fun createJavaProject() {
            project = newProject()
            project.pluginManager.apply("java")
            options = project.createCoreJvmOptions()
            options.injectProject(project)
        }

        @Test
        fun `for a server, with its test library`() {
            options.server()

            project.implementation() shouldContainExactly listOf(serverLib)
            project.testImplementation() shouldContainExactly listOf(serverTestLib)
        }

        @Test
        fun `for a client, with its test library`() {
            options.client()

            project.implementation() shouldContainExactly listOf(clientLib)
            project.testImplementation() shouldContainExactly listOf(clientTestLib)
        }

        @Test
        fun `for both a server and a client`() {
            options.server()
            options.client()

            project.implementation() shouldContainExactlyInAnyOrder listOf(serverLib, clientLib)
            project.testImplementation() shouldContainExactlyInAnyOrder
                    listOf(serverTestLib, clientTestLib)
        }

        @Test
        fun `once, if requested repeatedly`() {
            options.server()
            options.server()

            project.implementation() shouldContainExactly listOf(serverLib)
            project.testImplementation() shouldContainExactly listOf(serverTestLib)
        }

        @Test
        fun `only when requested`() {
            options.libraryVersion.shouldNotBeEmpty()

            project.implementation().shouldBeEmpty()
            project.testImplementation().shouldBeEmpty()
        }

        @Test
        fun `without adding repositories`() {
            // `RootPlugin` applied to the project may have added its own.
            val before = project.repositories.toList()

            options.server()
            options.client()

            project.repositories.toList() shouldContainExactly before
        }

        private val serverLib = "io.spine:spine-server:${CoreJvm.version}"
        private val clientLib = "io.spine:spine-client:${CoreJvm.version}"
        private val serverTestLib = "io.spine.tools:server-testlib:${CoreJvm.version}"
        private val clientTestLib = "io.spine.tools:client-testlib:${CoreJvm.version}"
    }

    @Test
    fun `expose the version of the CoreJvm library`() {
        options.libraryVersion shouldBe CoreJvm.client.artifact.version
    }
}

private fun Project.implementation(): List<String> = dependenciesOf("implementation")

private fun Project.testImplementation(): List<String> = dependenciesOf("testImplementation")

/**
 * Obtains Maven coordinates of the dependencies declared in the given [configuration].
 */
private fun Project.dependenciesOf(configuration: String): List<String> =
    configurations.getByName(configuration)
        .dependencies
        .map { "${it.group}:${it.name}:${it.version}" }
