/*
 * Copyright 2025, TeamDev. All rights reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Redistribution and use in source and/or binary forms, with or without
 * modification, must retain the above copyright notice and the following
 * disclaimer.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS
 * "AS IS" AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT
 * LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR
 * A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT
 * OWNER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL,
 * SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT
 * LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE,
 * DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY
 * THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
 * OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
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
