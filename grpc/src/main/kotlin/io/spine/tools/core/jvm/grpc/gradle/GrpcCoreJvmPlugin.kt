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

package io.spine.tools.core.jvm.grpc.gradle

import io.spine.tools.core.jvm.gradle.coreJvmOptions
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware

/**
 * A Gradle plugin that controls enabling gRPC in a project.
 *
 *
 * The DSL syntax looks like this:
 *
 * ```kotlin
 * spine {
 *     coreJvm {
 *        grpc {
 *           enabled.set(true)
 *        }
 *     }
 * }
 * ```
 * The default value is `false`.
 *
 * The plugin adds [GrpcSettings] extension under [Project.coreJvmOptions].
 * The extension controls via its [enabled][GrpcSettings.enabled] property if the project gets gRPC.
 * The project must have Protobuf Gradle Plugin applied.
 */
public class GrpcCoreJvmPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        (target.coreJvmOptions as ExtensionAware)
            .extensions.create(GrpcSettings.NAME, GrpcSettings::class.java)
    }
}
