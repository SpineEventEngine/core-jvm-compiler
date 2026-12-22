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

package io.spine.tools.core.jvm.gradle.given

import io.spine.tools.core.jvm.gradle.Compiler
import io.spine.tools.core.jvm.gradle.plugins.KotlinGradlePlugin
import io.spine.tools.core.jvm.gradle.plugins.KspGradlePlugin
import io.spine.tools.core.jvm.gradle.plugins.Meta
import io.spine.tools.core.jvm.gradle.plugins.ProtobufGradlePlugin
import org.intellij.lang.annotations.Language

/**
 * The files of a TestKit build that applies the published CoreJvm Gradle Plugin by its ID.
 */
internal object PluginByIdBuild {

    /**
     * The version of the CoreJvm library with which the plugin under test is built.
     */
    val coreJvmVersion: String = systemProperty("core-jvm.version")

    /**
     * The Protobuf runtime coordinate pinned by the fixtures.
     */
    val protobufJava: String =
        "com.google.protobuf:protobuf-java:${systemProperty("protobuf.version")}"

    /**
     * The `repositories` block with Maven Local, the Spine repositories, and Maven Central.
     */
    val repos: String = """
        |repositories {
        |    mavenLocal()
        |    maven { url = uri("${ArtifactRegistry.releases}") }
        |    maven { url = uri("${ArtifactRegistry.snapshots}") }
        |    mavenCentral()
        |}""".trimMargin()

    /**
     * A build file that declares no project repositories.
     *
     * The code is valid in both Kotlin and Groovy build scripts.
     */
    val buildFileWithoutRepositories: String = """
        |buildscript {
        |    $repos
        |    configurations.all {
        |        // Pinned by the test, not by a consumer: this fixture
        |        // stands in for a published artifact, and the pin keeps
        |        // the plugin classpath off the pre-refresh runtime.
        |        resolutionStrategy.force("$protobufJava")
        |    }
        |    dependencies {
        |        classpath("${Compiler.pluginLib.artifact.coordinates}")
        |    }
        |}
        |plugins {
        |    id("java")
        |    id("org.jetbrains.kotlin.jvm") version "${KotlinGradlePlugin.version}"
        |    id("${ProtobufGradlePlugin.id}") version "${ProtobufGradlePlugin.version}"
        |    id("${KspGradlePlugin.id}") version "${KspGradlePlugin.version}"
        |    id("io.spine.core-jvm") version "${Meta.artifact.version}"
        |}
        |
        |group = "io.spine.tools.tests"
        |version = "1.0.0-SNAPSHOT"
        |""".trimMargin()

    /**
     * A build file that declares project repositories.
     */
    val buildFileApplyingPluginById: String = """
        |$buildFileWithoutRepositories
        |$repos
        |""".trimMargin()

    /**
     * The settings file that tells where to find the plugin.
     *
     * Maven Local goes first because the version under test is published only there.
     * If another repository went first and failed to respond, Gradle would report
     * the plugin as not found without looking into Maven Local.
     */
    @Language("kotlin")
    val settingsWithRepositories: String = """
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

/**
 * Obtains the value of the system property set by the `test` task
 * in `gradle-plugin/build.gradle.kts`.
 *
 * Reading it unchecked would put the literal `null` into the generated script, and
 * the TestKit build would fail on a coordinate that says nothing about the cause.
 */
private fun systemProperty(name: String): String =
    checkNotNull(System.getProperty(name)) {
        "System property `$name` is not set."
    }
