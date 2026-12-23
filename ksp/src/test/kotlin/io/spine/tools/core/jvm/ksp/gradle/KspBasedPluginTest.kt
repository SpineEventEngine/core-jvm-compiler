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

import com.google.devtools.ksp.gradle.KspAATask
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.spine.io.toUnixPath
import io.spine.testing.SlowTest
import io.spine.tools.compiler.gradle.plugin.Plugin
import io.spine.tools.gradle.project.sourceSets
import java.io.File
import org.gradle.api.Project
import org.gradle.kotlin.dsl.withType
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.CleanupMode
import org.junit.jupiter.api.io.TempDir

@DisplayName("`KspBasedPlugin` should")
@SlowTest
internal class KspBasedPluginTest {

    companion object {

        private lateinit var projectDir: File
        private lateinit var project: Project

        /**
         * Creates the project in the given directory.
         *
         * The directory is set not to be cleaned up by JUnit because cleanup sometimes
         * fails under Windows.
         * See [this comment](https://github.com/gradle/gradle/issues/12535#issuecomment-1064926489)
         * on the corresponding issue for details:
         *
         * The [projectDir] is set to be removed in the [removeTempDir] method.
         *
         * @see removeTempDir
         */
        @BeforeAll
        @JvmStatic
        fun setupProject(@TempDir(cleanup = CleanupMode.NEVER) projectDir: File) {
            this.projectDir = projectDir

            project = ProjectBuilder.builder()
                .withProjectDir(projectDir)
                .build()

            project.buildscript.repositories.run {
                mavenLocal()
                mavenCentral()
            }

            project.pluginManager.run {
                apply("java")
                // This plugin is in the test classpath dependency, so it comes without the version.
                apply("org.jetbrains.kotlin.jvm")
                apply("com.google.protobuf")
                apply(Plugin::class.java) // Ensure `Project.generatedDir` property.
                apply(StubPlugin::class.java)
            }
            project.group = "io.spine.stubs"
            val customSourceSet = "integrationTest"
            project.sourceSets.run {
                create(customSourceSet)
            }

            val kotlinFile = projectDir.resolve("src/${customSourceSet}/kotlin/Test.kt")
            kotlinFile.parentFile.mkdirs()
            kotlinFile.writeText("class Test")
            kotlinFile.exists() shouldBe true

            // Force evaluation of the project.
            project.evaluationDependsOn(":")
        }

        @AfterAll
        @JvmStatic
        fun removeTempDir() {
            projectDir.deleteOnExit()
        }
    }

    @Test
    fun `apply the KSP plugin`() {
        project.pluginManager.hasPlugin(KspGradlePlugin.id) shouldNotBe null
    }

    @Test
    fun `add the processor and its libraries to KSP configurations`() {
        val dependencies = project.configurations.getByName("ksp").dependencies
            .map { "${it.group}:${it.name}:${it.version}" }
        dependencies shouldContainAll listOf(StubPlugin.PROCESSOR, StubPlugin.LIBRARY)
    }

    @Test
    fun `add no libraries by default`() {
        PlainPlugin().libraries shouldBe emptyList()
    }

    @Test
    @Disabled("Until `File.toRelativeString()` in `kotlin.io.Utils.kt` supports our case")
    fun `redirect KSP tasks output`() {
        val projectRoot = project.projectDir.absoluteFile.toUnixPath()
        val tasks = project.tasks.withType<KspAATask>()
        tasks.size shouldBeGreaterThan 0
        tasks.forEach { task ->
            arrayOf(
                task.kspConfig.outputBaseDir,
                task.kspConfig.javaOutputDir,
                task.kspConfig.kotlinOutputDir
            ).forEach {
                it.get().asFile.absoluteFile.toUnixPath().let { path ->
                    path shouldNotContain "/build/"
                    path shouldContain "$projectRoot/generated/ksp"
                }
            }
        }
    }
}

private class StubPlugin : KspBasedPlugin() {

    /**
     * We don't need real coordinates in this property because no compilation
     * takes place in these tests.
     */
    override val mavenCoordinates: String = PROCESSOR

    override val processorLibraries: List<String> = listOf(LIBRARY)

    companion object {
        const val PROCESSOR = "org.example:core:1.0.0"
        const val LIBRARY = "org.example:library:2.0.0"
    }
}

/**
 * A plugin whose processor needs no additional libraries.
 */
private class PlainPlugin : KspBasedPlugin() {

    override val mavenCoordinates: String = StubPlugin.PROCESSOR

    val libraries: List<String>
        get() = processorLibraries
}
