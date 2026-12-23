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

@file:JvmName("Artifacts")

package io.spine.tools.core.jvm.gradle.plugins

import io.spine.annotation.VisibleForTesting
import io.spine.tools.core.jvm.gradle.CoreJvmCompiler
import io.spine.tools.core.jvm.gradle.SPINE_TOOLS_GROUP
import io.spine.tools.meta.LazyDependency
import io.spine.tools.meta.LazyMeta
import io.spine.tools.meta.MavenArtifact
import io.spine.tools.meta.Module

/**
 * Provides the dependencies of the CoreJvm Compiler.
 *
 * The class is public because its [artifact] property is used in
 * the integration tests module.
 *
 * See `artifactMeta/addDependencies` in `build.gradle.kts` of this module.
 */
public object Meta : LazyMeta(CoreJvmCompiler.gradlePlugin) {

    /**
     * The Maven artifact of the CoreJvm Gradle Plugin.
     */
    @VisibleForTesting // See `CoreJvmPluginIgTest` under the `gradle-plugin` module.
    public val artifact: MavenArtifact
        get() = meta.artifact
}

/**
 * The dependency on Kotlin Gradle Plugin used when setting
 * the version of the plugin in integration tests.
 */
@VisibleForTesting
public object KotlinGradlePlugin {

    private val module = Module("org.jetbrains.kotlin", "kotlin-gradle-plugin")
    private val dependency: LazyDependency = LazyDependency(Meta, module)

    /**
     * The version of the plugin.
     */
    public val version: String = dependency.artifact.version
}

/**
 * The dependency on Protobuf Gradle Plugin.
 */
public object ProtobufGradlePlugin {

    /**
     * The ID of the plugin.
     */
    public const val id: String = "com.google.protobuf"

    /**
     * This module is used when setting the version of the plugin in integration tests.
     *
     * We do not have a compile dependency on the plugin from this module.
     * Instead, a `runtime` Maven dependency on the Protobuf Plugin is declared
     * in the `pom.xml` of the fat JAR artifact produced by the `compiler-plugins`
     * module.
     */
    private val module = Module("com.google.protobuf", "protobuf-gradle-plugin")
    private val dependency: LazyDependency = LazyDependency(Meta, module)

    /**
     * The version of the plugin.
     */
    @VisibleForTesting
    public val version: String = dependency.artifact.version
}

/**
 * The dependency on KSP Gradle Plugin.
 */
public object KspGradlePlugin {

    /**
     * The ID of the plugin.
     */
    public const val id: String = "com.google.devtools.ksp"

    /**
     * This module is used when setting the version of the plugin in integration tests.
     */
    private val module = Module("com.google.devtools.ksp", "symbol-processing-gradle-plugin")
    private val dependency: LazyDependency = LazyDependency(Meta, module)

    /**
     * The version of the plugin.
     */
    @VisibleForTesting
    public val version: String = dependency.artifact.version
}
