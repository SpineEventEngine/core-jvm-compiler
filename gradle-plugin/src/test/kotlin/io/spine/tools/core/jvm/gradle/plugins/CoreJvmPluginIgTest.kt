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

import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.spine.tools.core.jvm.gradle.Compiler
import io.spine.tools.core.jvm.gradle.given.ArtifactRegistry
import io.spine.tools.core.jvm.gradle.plugins.CompilerConfigPlugin.Companion.WRITE_COMPILER_PLUGINS_SETTINGS
import io.spine.tools.core.jvm.gradle.plugins.CoreJvmCompilerPlugins.API_ANNOTATIONS
import io.spine.tools.core.jvm.gradle.plugins.CoreJvmCompilerPlugins.APP_QUERY
import io.spine.tools.core.jvm.gradle.plugins.CoreJvmCompilerPlugins.COMPARABLE
import io.spine.tools.core.jvm.gradle.plugins.CoreJvmCompilerPlugins.ENTITY
import io.spine.tools.core.jvm.gradle.plugins.CoreJvmCompilerPlugins.MESSAGE_GROUP
import io.spine.tools.core.jvm.gradle.plugins.CoreJvmCompilerPlugins.SIGNAL
import io.spine.tools.core.jvm.gradle.plugins.CoreJvmCompilerPlugins.UUID
import io.spine.tools.core.jvm.gradle.plugins.WriteCompilerPluginsSettings.Companion.JAVA_CODE_STYLE_ID
import io.spine.tools.gradle.task.BaseTaskName
import io.spine.tools.gradle.task.TaskName
import io.spine.tools.gradle.testing.GradleProject
import io.spine.tools.gradle.testing.get
import java.io.File
import org.gradle.testkit.runner.TaskOutcome
import org.intellij.lang.annotations.Language
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

@DisplayName("`CoreJvmPlugin` published as a Maven artifact should")
internal class CoreJvmPluginIgTest {

    companion object {

        private const val PROTOBUF_VERSION_PROPERTY = "protobuf.version"

        /**
         * The Protobuf runtime coordinate pinned by the fixtures.
         *
         * The version arrives through a system property set by the `test` task
         * in `gradle-plugin/build.gradle.kts`. Reading it unchecked would put
         * the literal `null` into the generated script, and the TestKit build
         * would fail on a coordinate that says nothing about the cause.
         */
        private val protobufJava: String =
            checkNotNull(System.getProperty(PROTOBUF_VERSION_PROPERTY)) {
                "System property `$PROTOBUF_VERSION_PROPERTY` is not set."
            }.let { "com.google.protobuf:protobuf-java:$it" }

        val repos = """
            |repositories {
            |    mavenLocal()
            |    maven { url = uri("${ArtifactRegistry.releases}") }
            |    maven { url = uri("${ArtifactRegistry.snapshots}") }
            |    mavenCentral()
            |}""".trimMargin()

        @Language("kotlin")
        private val buildscriptWithFullClasspath = """
            |buildscript {
            |    $repos
            |    configurations.all {
            |        // Pinned by the test, not by a consumer: this fixture
            |        // stands in for a published artifact, and the pin keeps
            |        // the plugin classpath off the pre-refresh runtime.
            |        resolutionStrategy.force("$protobufJava")
            |        // Gradle pins `org.jetbrains:annotations` on a build script
            |        // classpath to the version its embedded Kotlin uses
            |        // (`strictly 13.0`), while `kotlinx-coroutines` requests a
            |        // later one. Forcing the pinned version resolves the conflict.
            |        resolutionStrategy.force("org.jetbrains:annotations:13.0")
            |    }
            |    dependencies {
            |        classpath("${Meta.artifact.coordinates}")
            |        classpath("${Compiler.pluginLib.artifact.coordinates}")
            |    }
            |}
            |""".trimMargin()

        @Language("kotlin")
        private val buildscriptWithShortClasspath = """
            |buildscript {
            |    $repos
            |    configurations.all {
            |        // Pinned by the test, not by a consumer: this fixture
            |        // stands in for a published artifact, and the pin keeps
            |        // the plugin classpath off the pre-refresh runtime.
            |        resolutionStrategy.force("$protobufJava")
            |        // Gradle pins `org.jetbrains:annotations` on a build script
            |        // classpath to the version its embedded Kotlin uses
            |        // (`strictly 13.0`), while `kotlinx-coroutines` requests a
            |        // later one. Forcing the pinned version resolves the conflict.
            |        resolutionStrategy.force("org.jetbrains:annotations:13.0")
            |    }
            |    dependencies {
            |        classpath("${Compiler.pluginLib.artifact.coordinates}")
            |    }
            |}
            |""".trimMargin()

        /**
         * The extension of the settings files in the Protobuf JSON format.
         */
        private const val JSON = "pb.json"

        /**
         * The names of the settings files written for the Compiler plugins.
         */
        private val settingsFiles = listOf(
            API_ANNOTATIONS,
            ENTITY,
            SIGNAL,
            MESSAGE_GROUP,
            UUID,
            COMPARABLE,
            APP_QUERY,
            JAVA_CODE_STYLE_ID
        ).map { "$it.$JSON" }

        private const val INTERNAL_METHOD_NAME = "internalForIgTest"

        /**
         * The build script code which adds [INTERNAL_METHOD_NAME] to the options of
         * the CoreJvm Gradle Plugin.
         *
         * The options are nested under the `spine` extension, so the code obtains them by type.
         */
        @Language("kotlin")
        private val addingInternalMethodName = """
            |
            |val spine = extensions.getByName("spine") as ExtensionAware
            |spine.extensions.getByType<io.spine.tools.core.jvm.gradle.CoreJvmOptions>()
            |    .annotation.internalMethodNames.add("$INTERNAL_METHOD_NAME")
            |""".trimMargin()

        /**
         * The build script code that enables gRPC in the options of
         * the CoreJvm Gradle Plugin.
         */
        @Language("kotlin")
        private val enablingGrpc = """
            |
            |spine {
            |    coreJvm {
            |        grpc {
            |            enabled = true
            |        }
            |    }
            |}
            |""".trimMargin()

        /**
         * The build script code that makes the CoreJvm Gradle Plugin add no CoreJvm libraries.
         */
        @Language("kotlin")
        private val addingNoLibraries = """
            |
            |spine.coreJvm {
            |    protoModel()
            |    module.addLibraries = false
            |}
            |""".trimMargin()

        /**
         * The build script code that makes the module a Proto Model.
         */
        @Language("kotlin")
        private val selectingProtoModel = """
            |
            |spine.coreJvm.protoModel()
            |""".trimMargin()

        /**
         * A proto file with a type that refers to a type of the CoreJvm core library.
         */
        private val protoUsingCoreType = """
            |syntax = "proto3";
            |
            |package given.model;
            |
            |import "spine/core/user_id.proto";
            |
            |option java_package = "io.spine.tools.core.jvm.given.model";
            |option java_outer_classname = "AuthorshipProto";
            |option java_multiple_files = true;
            |
            |message Authorship {
            |    spine.core.UserId author = 1;
            |}
            |""".trimMargin()

        /**
         * The name of the gRPC service declared in [serviceProto].
         *
         * gRPC Java names the generated class after the service.
         */
        private const val SERVICE_NAME = "PingService"

        /**
         * The name of the outer Java class of [serviceProto].
         *
         * gRPC Kotlin names the generated file after the outer class rather than the service.
         */
        private const val OUTER_CLASS_NAME = "PingProto"

        /**
         * A proto file that declares a gRPC service.
         */
        private val serviceProto = """
            |syntax = "proto3";
            |
            |package given.grpc;
            |
            |option java_package = "io.spine.tools.core.jvm.given.grpc";
            |option java_outer_classname = "$OUTER_CLASS_NAME";
            |option java_multiple_files = true;
            |
            |message Ping {
            |    string text = 1;
            |}
            |
            |service $SERVICE_NAME {
            |    rpc Send(Ping) returns (Ping);
            |}
            |""".trimMargin()

        /**
         * The build file that applies the CoreJvm Gradle Plugin by its ID and declares
         * no project repositories.
         */
        @Language("kotlin")
        private val buildFileWithoutRepositories = buildscriptWithShortClasspath + """
            |plugins {
            |    java
            |    kotlin("jvm").version("${KotlinGradlePlugin.version}")
            |    id("${ProtobufGradlePlugin.id}") version "${ProtobufGradlePlugin.version}"
            |    id("${KspGradlePlugin.id}") version "${KspGradlePlugin.version}"
            |    id("io.spine.core-jvm") version "${Meta.artifact.version}"
            |}
            |
            |group = "io.spine.tools.tests"
            |version = "1.0.0-SNAPSHOT"
            |""".trimMargin()

        /**
         * The build file of a project that applies the CoreJvm Gradle Plugin by its ID.
         */
        @Language("kotlin")
        private val buildFileApplyingPluginById = buildFileWithoutRepositories + """
            |
            |$repos
            |""".trimMargin()

        private const val PRINT_DEPENDENCIES = "printDependencies"

        /**
         * The build script code that selects the `CLIENT` module kind.
         */
        @Language("kotlin")
        private val selectingClient = """
            |
            |spine {
            |    coreJvm {
            |        module {
            |            kind = io.spine.tools.core.jvm.gradle.module.ModuleKind.CLIENT
            |        }
            |    }
            |}
            |""".trimMargin()

        /**
         * The build script code that registers the task printing the resolved artifacts of
         * the compilation classpaths, and the dependencies declared directly in
         * the `implementation` configuration.
         *
         * The declared dependencies tell what the CoreJvm Gradle Plugin adds. The classpath of
         * a server module has the CoreJvm client too, because the server depends on it.
         */
        @Language("kotlin")
        private val printingDependencies = """
            |
            |tasks.register("$PRINT_DEPENDENCIES") {
            |    doLast {
            |        listOf("compileClasspath", "testCompileClasspath").forEach { name ->
            |            configurations.getByName(name)
            |                .resolvedConfiguration.resolvedArtifacts
            |                .forEach { println(name + "=" + it.moduleVersion.id) }
            |        }
            |        configurations.getByName("implementation").dependencies
            |            .forEach { println("implementation=" + it.group + ":" + it.name) }
            |    }
            |}
            |""".trimMargin()

        /**
         * The settings script code that declares the repositories for all projects of
         * the build and makes Gradle fail if a project adds its own.
         */
        @Language("kotlin")
        private val prohibitingProjectRepositories = """
            |
            |dependencyResolutionManagement {
            |    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
            |    $repos
            |}
            |""".trimMargin()

        private const val CORE_JVM_VERSION_PROPERTY = "core-jvm.version"

        /**
         * The version of CoreJvm which the CoreJvm Gradle Plugin is built with, and adds to
         * the projects.
         */
        private val coreJvmVersion: String by lazy {
            checkNotNull(System.getProperty(CORE_JVM_VERSION_PROPERTY)) {
                "System property `$CORE_JVM_VERSION_PROPERTY` is not set."
            }
        }

        /**
         * The build script code that adds the dependency on the CoreJvm server.
         *
         * The dependency goes to the compiled code only. The server in the classpath of
         * KSP processors is the one that the published plugin adds.
         */
        private val dependingOnServer: String by lazy {
            """
            |
            |dependencies {
            |    implementation("io.spine:spine-server:$coreJvmVersion")
            |}
            |""".trimMargin()
        }

        /**
         * The build script code that forces an older server in the classpath of
         * KSP processors.
         *
         * CoreJvm `2.0.0-SNAPSHOT.950` has all the classes that the receptor check uses,
         * but not the function describing a method with several receptor annotations.
         */
        @Language("kotlin")
        private val forcingOlderServer = """
            |
            |configurations.matching { it.name.startsWith("ksp") }.configureEach {
            |    resolutionStrategy.force("io.spine:spine-server:2.0.0-SNAPSHOT.950")
            |}
            |""".trimMargin()

        /**
         * An event reactor with a method which has several receptor annotations.
         */
        @Language("kotlin")
        private val severalAnnotations = """
            |package given.receptor
            |
            |import io.spine.core.Subscribe
            |import io.spine.server.event.AbstractEventReactor
            |import io.spine.server.event.NoReaction
            |import io.spine.server.event.React
            |
            |class Watcher : AbstractEventReactor() {
            |    @React
            |    @Subscribe
            |    fun on(event: NoReaction): NoReaction = event
            |}
            |""".trimMargin()

        /**
         * An event reactor with a static receptor, which the runtime rejects.
         */
        @Language("kotlin")
        private val staticReceptor = """
            |package given.receptor
            |
            |import io.spine.server.event.AbstractEventReactor
            |import io.spine.server.event.NoReaction
            |import io.spine.server.event.React
            |
            |class Watcher : AbstractEventReactor() {
            |    companion object {
            |        @JvmStatic
            |        @React
            |        fun on(event: NoReaction): NoReaction = event
            |    }
            |}
            |""".trimMargin()

        @Language("kotlin")
        private val settingsFile = """
            |rootProject.name = "core-jvm-plugin-ig-test"
        """.trimMargin()

        /**
         * The settings file of a project that applies the CoreJvm Gradle Plugin by its ID.
         *
         * Maven Local goes first because the version under test is published only there.
         * If another repository went first and failed to respond, Gradle would report
         * the plugin as not found without looking into Maven Local.
         */
        @Language("kotlin")
        val settingsWithRepositories = """
            |rootProject.name = "core-jvm-plugin-ig-test"
            |pluginManagement {
            |    repositories {
            |        mavenLocal()
            |        gradlePluginPortal()
            |        maven { url = uri("${ArtifactRegistry.releases}") }
            |        maven { url = uri("${ArtifactRegistry.snapshots}") }
            |        mavenCentral()
            |    }
            |}
            |""".trimMargin()
    }

    @Test
    fun `apply to a single-module project via classpath`(@TempDir projectDir: File) {
        @Language("kotlin")
        val buildFile = buildscriptWithFullClasspath + """
            |plugins {
            |    java
            |    kotlin("jvm").version("${KotlinGradlePlugin.version}")
            |    id("com.google.protobuf").version("${ProtobufGradlePlugin.version}")
            |}
            |
            |apply(plugin = "io.spine.core-jvm")
            |
            |group = "io.spine.tools.tests"
            |version = "1.0.0-SNAPSHOT"
            |
            |tasks.register("verify") {
            |    doLast {
            |        println("`CoreJvmPlugin` applied via `classpath` successfully.")
            |    }
            |}
            |""".trimMargin()
        val project = GradleProject.setupAt(projectDir)
            .withSharedTestKitDirectory()
            .addFile("settings.gradle.kts", settingsFile.lines())
            .addFile("build.gradle.kts", buildFile.lines())
            .create()
        val verify = TaskName.of("verify")
        val result = project.executeTask(verify)
        result[verify] shouldBe TaskOutcome.SUCCESS
    }

    @Test
    fun `apply Protobuf Gradle Plugin automatically, if not yet applied`(
        @TempDir projectDir: File
    ) {
        @Language("kotlin")
        val buildFile = buildscriptWithFullClasspath + """
            |plugins {
            |    java
            |    kotlin("jvm").version("${KotlinGradlePlugin.version}")
            |}
            |
            |apply(plugin = "io.spine.core-jvm")
            |
            |group = "io.spine.tools.tests"
            |version = "1.0.0-SNAPSHOT"
            |
            |tasks.register("verify") {
            |    doLast {
            |        println("`CoreJvmPlugin` applied via `classpath` successfully.")
            |    }
            |}
            |""".trimMargin()
        val project = GradleProject.setupAt(projectDir)
            .withSharedTestKitDirectory()
            .addFile("settings.gradle.kts", settingsFile.lines())
            .addFile("build.gradle.kts", buildFile.lines())
            .create()
        val verify = TaskName.of("verify")
        val result = project.executeTask(verify)
        result[verify] shouldBe TaskOutcome.SUCCESS
    }

    @Test
    fun `be available via its ID and version`(@TempDir projectDir: File) {
        val project = GradleProject.setupAt(projectDir)
            .withSharedTestKitDirectory()
            .addFile("settings.gradle.kts", settingsWithRepositories.lines())
            .addFile("build.gradle.kts", buildFileApplyingPluginById.lines())
            .create()
        val task = BaseTaskName.build
        val result = project.executeTask(task)
        result[task] shouldBe TaskOutcome.SUCCESS
    }

    @Test
    fun `write settings of the Compiler plugins with the configuration cache`(
        @TempDir projectDir: File
    ) {
        val project = GradleProject.setupAt(projectDir)
            .withSharedTestKitDirectory()
            .withOptions("--configuration-cache")
            .addFile("settings.gradle.kts", settingsWithRepositories.lines())
            .addFile("build.gradle.kts", buildFileApplyingPluginById.lines())
            .create()
        val task = TaskName.of(WRITE_COMPILER_PLUGINS_SETTINGS)

        val first = project.executeTask(task)
        first[task] shouldBe TaskOutcome.SUCCESS
        first.output shouldContain "Configuration cache entry stored."
        projectDir.settingsDir().list().orEmpty().toList() shouldContainExactlyInAnyOrder
                settingsFiles

        val second = project.executeTask(task)
        second[task] shouldBe TaskOutcome.UP_TO_DATE
        second.output shouldContain "Configuration cache entry reused."
    }

    @Test
    fun `rewrite the settings when the options of the project change`(
        @TempDir projectDir: File
    ) {
        val project = GradleProject.setupAt(projectDir)
            .withSharedTestKitDirectory()
            .addFile("settings.gradle.kts", settingsWithRepositories.lines())
            .addFile("build.gradle.kts", buildFileApplyingPluginById.lines())
            .create()
        val task = TaskName.of(WRITE_COMPILER_PLUGINS_SETTINGS)
        project.executeTask(task)[task] shouldBe TaskOutcome.SUCCESS

        projectDir.resolve("build.gradle.kts").appendText(addingInternalMethodName)
        project.executeTask(task)[task] shouldBe TaskOutcome.SUCCESS

        val annotationSettings = projectDir.settingsDir().resolve("$API_ANNOTATIONS.$JSON")
        annotationSettings.readText() shouldContain INTERNAL_METHOD_NAME
    }

    /**
     * Adds no CoreJvm libraries because the CoreJvm server brings the gRPC libraries too,
     * and would hide their absence from the dependencies that enabling gRPC adds.
     */
    @Test
    fun `generate and compile gRPC code, if gRPC is enabled`(@TempDir projectDir: File) {
        val buildFile = buildFileApplyingPluginById +
                addingNoLibraries + enablingGrpc + printingDependencies
        val project = GradleProject.setupAt(projectDir)
            .withSharedTestKitDirectory()
            .addFile("settings.gradle.kts", settingsWithRepositories.lines())
            .addFile("build.gradle.kts", buildFile.lines())
            .addFile("src/main/proto/given/grpc/ping.proto", serviceProto.lines())
            .create()
        val task = TaskName.of("classes")
        project.executeTask(task)[task] shouldBe TaskOutcome.SUCCESS

        val generatedFiles = projectDir.resolve("build").walk().map { it.name }.toList()
        generatedFiles shouldContainAll
                listOf("${SERVICE_NAME}Grpc.java", "${OUTER_CLASS_NAME}GrpcKt.kt")

        val dependencies = project.executeTask(TaskName.of(PRINT_DEPENDENCIES)).output
        dependencies shouldContain "\ncompileClasspath=io.grpc:grpc-stub:"
        dependencies shouldNotContain "=io.spine:spine-server:"
        dependencies shouldNotContain "=io.spine.tools:server-testlib:"
    }

    @Test
    fun `make the module a server, if the build script does not set its kind`(
        @TempDir projectDir: File
    ) {
        val buildFile = buildFileApplyingPluginById + printingDependencies
        val project = GradleProject.setupAt(projectDir)
            .withSharedTestKitDirectory()
            .addFile("settings.gradle.kts", settingsWithRepositories.lines())
            .addFile("build.gradle.kts", buildFile.lines())
            .create()

        val result = project.executeTask(TaskName.of(PRINT_DEPENDENCIES))

        val lines = result.output.lines()
        lines shouldContain "compileClasspath=io.spine:spine-server:$coreJvmVersion"
        lines shouldContain "testCompileClasspath=io.spine.tools:server-testlib:$coreJvmVersion"
        result.output shouldNotContain "\ncompileClasspath=io.spine.tools:server-testlib:"
    }

    @Test
    fun `configure the module kind in nested blocks`(@TempDir projectDir: File) {
        val buildFile = buildFileApplyingPluginById + selectingClient + printingDependencies
        val project = GradleProject.setupAt(projectDir)
            .withSharedTestKitDirectory()
            .addFile("settings.gradle.kts", settingsWithRepositories.lines())
            .addFile("build.gradle.kts", buildFile.lines())
            .create()

        val result = project.executeTask(TaskName.of(PRINT_DEPENDENCIES))

        val lines = result.output.lines()
        lines shouldContain "compileClasspath=io.spine:spine-client:$coreJvmVersion"
        lines shouldContain "testCompileClasspath=io.spine.tools:client-testlib:$coreJvmVersion"
        result.output shouldNotContain "\ncompileClasspath=io.spine.tools:client-testlib:"
        result.output shouldNotContain "=io.spine:spine-server:"
    }

    @Test
    fun `build a Proto Model module that uses types of the core library`(
        @TempDir projectDir: File
    ) {
        val buildFile = buildFileApplyingPluginById + selectingProtoModel + printingDependencies
        val project = GradleProject.setupAt(projectDir)
            .withSharedTestKitDirectory()
            .addFile("settings.gradle.kts", settingsWithRepositories.lines())
            .addFile("build.gradle.kts", buildFile.lines())
            .addFile("src/main/proto/given/model/authorship.proto", protoUsingCoreType.lines())
            .create()
        val task = TaskName.of("classes")
        project.executeTask(task)[task] shouldBe TaskOutcome.SUCCESS

        val output = project.executeTask(TaskName.of(PRINT_DEPENDENCIES)).output
        output.lines() shouldContain "compileClasspath=io.spine:spine-core:$coreJvmVersion"
        // The Kotlin plugin creates the `api` configuration, so the library goes there.
        output shouldNotContain "\nimplementation=io.spine:spine-core"
        output shouldContain "\ntestCompileClasspath=io.spine.tools:base-testlib:"
        output shouldNotContain "\ncompileClasspath=io.spine.tools:base-testlib:"
        output shouldNotContain "=io.spine:spine-server:"
        output shouldNotContain "=io.spine:spine-client:"
    }

    @Test
    fun `switch to a server without adding repositories, if the build prohibits them`(
        @TempDir projectDir: File
    ) {
        val settings = settingsWithRepositories + prohibitingProjectRepositories
        // The default kind is `SERVER`, so start with another one.
        val buildFile = buildFileWithoutRepositories + selectingClient +
                "\nspine.coreJvm.server()\n" + printingDependencies
        val project = GradleProject.setupAt(projectDir)
            .withSharedTestKitDirectory()
            .addFile("settings.gradle.kts", settings.lines())
            .addFile("build.gradle.kts", buildFile.lines())
            .create()

        val result = project.executeTask(TaskName.of(PRINT_DEPENDENCIES))

        result.output shouldContain "\ncompileClasspath=io.spine:spine-server:"
        result.output shouldContain "\nimplementation=io.spine:spine-server"
        result.output shouldNotContain "\nimplementation=io.spine:spine-client"
    }

    /**
     * Guards the version of the server which the published plugin adds to the classpath
     * of KSP processors in a consumer project.
     *
     * If the server is older than the receptor check needs, the check is turned off
     * with a warning, and the build passes.
     */
    @Test
    fun `check receptors at compile time`(@TempDir projectDir: File) {
        val project = GradleProject.setupAt(projectDir)
            .withSharedTestKitDirectory()
            .addFile("settings.gradle.kts", settingsWithRepositories.lines())
            .addFile("build.gradle.kts", (buildFileApplyingPluginById + dependingOnServer).lines())
            .addFile("src/main/kotlin/given/receptor/Watcher.kt", staticReceptor.lines())
            .create()

        val result = project.executeAndFail(TaskName.of("kspKotlin"))

        result.output shouldContain "`given.receptor.Watcher.on(NoReaction)` is annotated" +
                " with `@React`, but it is static"
        result.output shouldNotContain "Misplaced receptors are not checked at compile time"
    }

    @Test
    fun `turn off the receptor check, if the project forces a server too old for it`(
        @TempDir projectDir: File
    ) {
        val buildFile = buildFileApplyingPluginById + dependingOnServer + forcingOlderServer
        val project = GradleProject.setupAt(projectDir)
            .withSharedTestKitDirectory()
            .addFile("settings.gradle.kts", settingsWithRepositories.lines())
            .addFile("build.gradle.kts", buildFile.lines())
            .addFile("src/main/kotlin/given/receptor/Watcher.kt", severalAnnotations.lines())
            .create()

        val result = project.executeTask(TaskName.of("kspKotlin"))

        result.output shouldContain "Misplaced receptors are not checked at compile time"
    }
}

/**
 * Obtains the directory to which the CoreJvm Gradle Plugin writes the settings
 * of the Compiler plugins in the project located in this directory.
 */
private fun File.settingsDir(): File = resolve("build/spine/compiler/settings")
