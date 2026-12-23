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

import io.spine.tools.core.jvm.gradle.SPINE_TOOLS_GROUP
import io.spine.tools.meta.LazyDependency
import io.spine.tools.meta.LazyMeta
import io.spine.tools.meta.Module

/**
 * Provides dependencies of this module stored in resources by Artifact Meta Gradle plugin.
 *
 * See `artifactMeta/addDependencies` in `build.gradle.kts` of this module.
 */
internal object Meta : LazyMeta(Module(SPINE_TOOLS_GROUP, "core-jvm-grpc"))

/**
 * Dependencies of gRPC that [GrpcCoreJvmPlugin] passes to the project
 * it is applied to.
 */
internal object GrpcKotlin {

    /**
     * The Maven group of the artifacts.
     */
    private const val group = "io.grpc"

    private fun dependency(artifact: String) = LazyDependency(Meta, Module(group, artifact))

    /**
     * The artifact of Java gRPC plugin to `protoc`.
     */
    internal val javaProtocPlugin = dependency("protoc-gen-grpc-java")

    /**
     * The artifact of Kotlin gRPC plugin to `protoc`.
     */
    internal val kotlinProtocPlugin = dependency("protoc-gen-grpc-kotlin")

    /**
     * The libraries that the generated gRPC code needs to compile.
     *
     * `grpc-stub` is listed though `grpc-kotlin-stub` depends on it, because the latter
     * brings an older version, which lacks the methods called by the generated Java code.
     */
    internal val libraries = listOf(
        "grpc-protobuf",
        "grpc-stub",
        "grpc-kotlin-stub"
    ).map { dependency(it) }
}
