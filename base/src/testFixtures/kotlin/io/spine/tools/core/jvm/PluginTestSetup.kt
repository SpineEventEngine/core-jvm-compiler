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

package io.spine.tools.core.jvm

import com.google.protobuf.Descriptors.GenericDescriptor
import com.google.protobuf.Message
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.spine.tools.compiler.backend.DescriptorFilter
import io.spine.tools.compiler.jvm.style.JavaCodeStyleFormatterPlugin
import io.spine.tools.compiler.params.Directories
import io.spine.tools.compiler.params.WorkingDirectory
import io.spine.tools.compiler.plugin.Plugin
import io.spine.tools.compiler.render.SourceFile
import io.spine.tools.compiler.render.SourceFileSet
import io.spine.tools.compiler.settings.SettingsDirectory
import io.spine.testing.compiler.PipelineSetup
import io.spine.testing.compiler.PipelineSetup.Companion.byResources
import io.spine.testing.compiler.pipelineParams
import io.spine.testing.compiler.withRequestFile
import io.spine.testing.compiler.withSettingsDir
import io.spine.format.Format
import io.spine.tools.code.Java
import io.spine.tools.code.SourceSetName
import io.spine.tools.core.jvm.gradle.settings.CoreJvmCompilerSettings
import io.spine.tools.validation.java.JavaValidationPlugin
import io.spine.type.toJson
import java.nio.file.Path
import kotlin.io.path.exists
import org.gradle.api.Project
import org.gradle.testfixtures.ProjectBuilder

/**
 * An abstract base for companion objects of test suites testing
 * a Spine Compiler plugin provided by a module of the CoreJvm Compiler.
 *
 * @param S The type of the plugin settings in the form of a Protobuf message.
 */
abstract class PluginTestSetup<S: Message>(
    protected val plugin: Plugin,
    protected val settingsId: String
) {

    /**
     * The source file set generated as the result of [running a pipeline][runPipeline].
     */
    protected lateinit var sourceFileSet: SourceFileSet

    /**
     * Creates a Gradle project to be used in the tests.
     *
     * @param dir the project directory.
     */
    protected fun createProject(dir: Path): Project {
        return ProjectBuilder.builder().withProjectDir(dir.toFile()).build()
    }

    /**
     * Creates settings for the [plugin] under the test.
     *
     * Please use [createCompilerSettings] for obtaining all default code
     * generation settings and then get its part for your plugin.
     */
    protected abstract fun createSettings(projectDir: Path): S

    /**
     * Plugins to run in the pipeline together with the [plugin] under the test.
     *
     * The plugins run after the [plugin] under the test, in the given order.
     * Override this method to test how the [plugin] works with other plugins
     * of the CoreJvm Compiler.
     *
     * @param projectDir The directory of the project to create the settings in.
     */
    protected open fun companionPlugins(projectDir: Path): List<CompanionPlugin> = emptyList()

    /**
     * Creates default compiler settings created for a project when
     * the CoreJvm Compiler Gradle plugin is applied.
     *
     * The method mimics the call to
     * [CoreJvmOptions.injectProject][io.spine.tools.core.jvm.gradle.CoreJvmOptions.injectProject]
     * performed by `CoreJvmPlugin`.
     */
    protected fun createCompilerSettings(projectDir: Path): CoreJvmCompilerSettings {
        val project = createProject(projectDir)
        val compilerSettings = CoreJvmCompilerSettings(project)
        return compilerSettings
    }

    /**
     * Creates an instance of [PipelineSetup] with the given parameters.
     *
     * [settings], together with the settings of the [companion plugins][companionPlugins],
     * will be written to the [WorkingDirectory.settingsDirectory] before
     * creation of a [Pipeline][io.spine.tools.compiler.backend.Pipeline].
     *
     * @param projectDir The directory to create the compilation environment.
     * @param settings The plugin settings used by the test.
     * @param descriptorFilter The filter to accept descriptors during the compilation.
     *   Accepts all by default.
     */
    fun setup(
        projectDir: Path,
        settings: S,
        descriptorFilter: (GenericDescriptor) -> Boolean = { true }
    ): PipelineSetup {
        val workingDir = projectDir.resolve("build").resolve(Directories.COMPILER_WORKING_DIR)
        val workingDirectory = WorkingDirectory(workingDir)
        val requestFile = workingDirectory.requestDirectory.file(SourceSetName("testFixtures"))
        val params = pipelineParams {
            withRequestFile(requestFile)
            withSettingsDir(workingDirectory.settingsDirectory.path)
        }
        val outputDir = projectDir.resolve("output")
        outputDir.toFile().mkdirs()
        val companions = companionPlugins(projectDir)
        val setup = byResources(
            params = params,
            plugins = buildList {
                // Apply the Java Validation plugin first to ensure
                // that custom validations are handled by the Validation backend.
                add(JavaValidationPlugin())
                add(plugin)
                addAll(companions.map { it.plugin })
                // We want to be able to see the code in debug formatted for easier reading.
                add(JavaCodeStyleFormatterPlugin())
            },
            outputRoot = outputDir,
            descriptorFilter = descriptorFilter
        ) { dir ->
            dir.writeSettings(settingsId, settings)
            companions.forEach {
                dir.writeSettings(it.settingsId, it.settings)
            }
        }
        return setup
    }

    private fun SettingsDirectory.writeSettings(id: String, settings: Message) {
        write(id, Format.ProtoJson, settings.toJson())
    }

    /**
     * Descriptors excluded from [runPipeline] by default.
     *
     * Override this method to keep types that intentionally fail compilation
     * (e.g., compile-fail fixtures) out of the regular pipeline runs. Such types
     * are exercised separately by dedicated error specs which run the pipeline
     * [accepting only][io.spine.testing.compiler.acceptingOnly] the type of interest.
     */
    protected open fun defaultExclusions(): List<GenericDescriptor> = emptyList()

    /**
     * Runs the pipeline with the plugin settings obtained from [createSettings].
     *
     * @param excludedDescriptors The descriptors to be excluded from the compilation.
     *   Defaults to [defaultExclusions].
     * @see createSettings
     */
    fun runPipeline(
        projectDir: Path,
        excludedDescriptors: List<GenericDescriptor> = defaultExclusions()
    ) {
        val descriptorFilter: DescriptorFilter = {
            excludedDescriptors.find { d -> d.fullName == it.fullName } == null
        }
        runPipeline(projectDir, descriptorFilter)
    }

    /**
     * Runs the pipeline with the plugin settings obtained from [createSettings] and
     * given descriptor filter.
     *
     * @see createSettings
     */
    fun runPipeline(
        projectDir: Path,
        descriptorFilter: DescriptorFilter
    ) {
        // Clear the cache of previously parsed files to avoid repeated code generation.
        SourceFile.clearCache()
        val settings = createSettings(projectDir)
        val setup = setup(projectDir, settings, descriptorFilter)
        val pipeline = setup.createPipeline()
        pipeline()
        this.sourceFileSet = pipeline.sources[0]
    }

    /**
     * Obtains paths to source files taking the [packageDir] and simple names of the classes.
     */
    fun files(packageDir: Path, vararg classNames: String): List<Path> {
        return classNames.map { packageDir.resolve("$it.java") }
    }

    /**
     * Locates the file with the given [path], asserting its existence.
     */
    fun file(path: Path): SourceFile<Java> {
        val file = sourceFileSet.find(path)
        file shouldNotBe null
        file!!.outputPath.exists() shouldBe true
        @Suppress("UNCHECKED_CAST")
        return file as SourceFile<Java>
    }
}

/**
 * A plugin which runs in a test pipeline together with the plugin under the test.
 *
 * @property plugin The plugin to run.
 * @property settingsId The ID under which the [settings] of the [plugin] are written.
 * @property settings The settings of the [plugin].
 *
 * @see PluginTestSetup.companionPlugins
 */
class CompanionPlugin(
    val plugin: Plugin,
    val settingsId: String,
    val settings: Message
)
