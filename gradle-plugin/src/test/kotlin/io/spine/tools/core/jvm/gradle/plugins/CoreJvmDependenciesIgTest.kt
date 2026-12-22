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

package io.spine.tools.core.jvm.gradle.plugins

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.string.shouldContain
import io.spine.tools.core.jvm.gradle.given.PluginByIdBuild.buildFileWithoutRepositories
import io.spine.tools.core.jvm.gradle.given.PluginByIdBuild.coreJvmVersion
import io.spine.tools.core.jvm.gradle.given.PluginByIdBuild.repos
import io.spine.tools.core.jvm.gradle.given.PluginByIdBuild.settingsWithRepositories
import io.spine.tools.gradle.task.TaskName
import io.spine.tools.gradle.testing.GradleProject
import java.io.File
import org.intellij.lang.annotations.Language
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

@DisplayName("Dependency DSL of the published `CoreJvmPlugin` should")
internal class CoreJvmDependenciesIgTest {

    companion object {

        private const val COMPILE = "compileClasspath"
        private const val TEST_COMPILE = "testCompileClasspath"
        private const val PRINT_CLASSPATHS = "printClasspaths"

        private val server = "io.spine:spine-server:$coreJvmVersion"
        private val client = "io.spine:spine-client:$coreJvmVersion"
        private val serverTestLib = "io.spine.tools:server-testlib:$coreJvmVersion"
        private val clientTestLib = "io.spine.tools:client-testlib:$coreJvmVersion"

        /**
         * The code that registers the task printing the resolved artifacts of the classpaths.
         *
         * The task fails if a dependency cannot be resolved.
         * The code is valid in both Kotlin and Groovy build scripts.
         */
        private val printingClasspaths = listOf(COMPILE, TEST_COMPILE).joinToString(
            prefix = "\ntasks.register(\"$PRINT_CLASSPATHS\") {\n    doLast {\n",
            separator = "\n",
            postfix = "\n    }\n}\n"
        ) {
            """
            |        configurations.getByName("$it")
            |            .resolvedConfiguration.resolvedArtifacts
            |            .forEach { println("$it=" + it.moduleVersion.id) }
            """.trimMargin()
        }

        /**
         * The settings which forbid projects to declare repositories.
         */
        @Language("kotlin")
        private val settingsForbiddingProjectRepositories = settingsWithRepositories + """
            |dependencyResolutionManagement {
            |    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
            |    $repos
            |}
            |""".trimMargin()
    }

    @Test
    fun `add the server in a project which must not declare repositories`(
        @TempDir projectDir: File
    ) {
        val output = projectDir.printClasspaths(
            "spine.coreJvm.server()",
            settings = settingsForbiddingProjectRepositories
        )

        output.artifactsOf(COMPILE).run {
            shouldContain(server)
            shouldNotContain(serverTestLib)
        }
        output.artifactsOf(TEST_COMPILE) shouldContainAll listOf(server, serverTestLib)
    }

    @Test
    fun `add the client without the server`(@TempDir projectDir: File) {
        val output = projectDir.printClasspaths("spine { coreJvm { client() } }")

        output.artifactsOf(COMPILE).run {
            shouldContain(client)
            shouldNotContain(server)
            shouldNotContain(clientTestLib)
        }
        output.artifactsOf(TEST_COMPILE).run {
            shouldContainAll(listOf(client, clientTestLib))
            shouldNotContain(server)
            shouldNotContain(serverTestLib)
        }
    }

    @Test
    fun `add nothing unless requested`(@TempDir projectDir: File) {
        val output = projectDir.printClasspaths("")

        val artifacts = output.artifactsOf(COMPILE) + output.artifactsOf(TEST_COMPILE)
        // Make sure that the output has the artifacts which the plugin always adds.
        artifacts.map { it.artifactName() } shouldContain "spine-time"
        artifacts.filter {
            it.artifactName() in setOf(server, client, serverTestLib, clientTestLib)
                .map { module -> module.artifactName() }
        }.shouldBeEmpty()
    }

    @Test
    fun `work in a Groovy build script`(@TempDir projectDir: File) {
        val output = projectDir.printClasspaths(
            """
            |spine.coreJvm.server()
            |println("libraryVersion=" + spine.coreJvm.libraryVersion)
            """.trimMargin(),
            buildFileName = "build.gradle"
        )

        output shouldContain "libraryVersion=$coreJvmVersion"
        output.artifactsOf(COMPILE) shouldContain server
        output.artifactsOf(TEST_COMPILE) shouldContain serverTestLib
    }

    /**
     * Creates a project in this directory, resolves its classpaths, and returns the build output.
     *
     * @param dslCode The code to add to the build script.
     */
    private fun File.printClasspaths(
        dslCode: String,
        settings: String = settingsWithRepositories,
        buildFileName: String = "build.gradle.kts"
    ): String {
        val buildFile = "$buildFileWithoutRepositories\n$dslCode\n$printingClasspaths"
        val project = GradleProject.setupAt(this)
            .withSharedTestKitDirectory()
            .addFile("settings.gradle.kts", settings.lines())
            .addFile(buildFileName, buildFile.lines())
            .create()
        return project.executeTask(TaskName.of(PRINT_CLASSPATHS)).output
    }
}

/**
 * Obtains Maven coordinates of the artifacts printed for the given [configuration].
 */
private fun String.artifactsOf(configuration: String): List<String> =
    lines().filter { it.startsWith("$configuration=") }
        .map { it.substringAfter('=') }

/**
 * Obtains the artifact name from these Maven coordinates.
 */
private fun String.artifactName(): String = split(':')[1]
