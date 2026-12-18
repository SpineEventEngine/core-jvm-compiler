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

import com.google.protobuf.gradle.ProtobufPlugin
import io.spine.string.simply
import io.spine.tools.core.jvm.VersionHolder
import io.spine.tools.core.jvm.gradle.CoreJvmOptions
import io.spine.tools.core.jvm.gradle.CoreJvmOptions.Companion.name
import io.spine.tools.core.jvm.gradle.coreJvmOptions
import io.spine.tools.core.jvm.gradle.debug
import io.spine.tools.core.jvm.gradle.info
import io.spine.tools.core.jvm.grpc.gradle.GrpcCoreJvmPlugin
import io.spine.tools.core.jvm.routing.gradle.RoutingPlugin
import io.spine.tools.gradle.DslSpec
import io.spine.tools.gradle.lib.LibraryPlugin
import io.spine.tools.time.gradle.TimeGradlePlugin
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply

/**
 * The CoreJvm Compiler plugin for Gradle.
 *
 * Applies all CoreJvm Compiler sub-plugins to the given project.
 */
public class CoreJvmPlugin : LibraryPlugin<CoreJvmOptions>(
    DslSpec(name(), CoreJvmOptions::class)
) {

    public companion object {

        /**
         * The ID of the Gradle plugin.
         *
         * Make sure it is sync with the name of the file under `resources/META-INF/`.
         */
        public const val ID: String = "io.spine.core-jvm"
    }

    public override fun apply(project: Project) {
        super.apply(project)
        project.run {
            applyProtobufPlugin()
            pluginManager.withPlugin(ProtobufGradlePlugin.id) { _ ->
                applyCoreJvmPlugins()
            }
        }
    }
}

/**
 * Applies [ProtobufGradlePlugin] if it has not been applied yet.
 */
private fun Project.applyProtobufPlugin() {
    if (!pluginManager.hasPlugin(ProtobufGradlePlugin.id)) {
        // We carry the plugin as a runtime dependency of the fat JAR.
        project.apply<ProtobufPlugin>()
    }
}

private fun Project.applyCoreJvmPlugins() {
    logApplying()
    val extension = project.coreJvmOptions
    extension.injectProject(project)
    createAndApplyPlugins()
}

private fun Project.logApplying() {
    val version = VersionHolder.version.value
    logger.info { "Applying `${simply<CoreJvmPlugin>()}` (version: $version) to `$name`." }
}

/**
 * Creates all the plugins that are parts of the CoreJvm Compiler and
 * applies them to this project.
 */
private fun Project.createAndApplyPlugins() {
    val plugins: List<Plugin<Project>> = listOf(
        CleaningPlugin(),
        GrpcCoreJvmPlugin(),
        CompilerConfigPlugin(),
        RoutingPlugin(),
        TimeGradlePlugin(),
    )
    plugins.forEach {
        doApply(it)
    }
}

private fun Project.doApply(plugin: Plugin<Project>) {
    logger.debug { "Applying `${plugin.javaClass.name}` plugin." }
    plugin.apply(project)
}
