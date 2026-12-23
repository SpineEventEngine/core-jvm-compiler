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

import io.spine.dependency.lib.Grpc
import io.spine.dependency.lib.GrpcKotlin
import io.spine.dependency.lib.Protobuf

plugins {
    module
    id("io.spine.artifact-meta")
}

/**
 * The ID used for publishing this module.
 */
val moduleArtifactId = "core-jvm-grpc"

artifactMeta {
    artifactId.set(moduleArtifactId)
    addDependencies(
        // Add gRPC `protoc` plugin artifacts as we pass it to Protobuf Gradle Plugin.
        Grpc.ProtocPlugin.artifact,
        GrpcKotlin.ProtocPlugin.artifact,
        // Add the libraries that the generated code needs. They are listed with versions
        // because `Grpc` declares its modules without them, relying on the BOM.
        "${Grpc.protobuf}:${Grpc.version}",
        "${Grpc.stub}:${Grpc.version}",
        GrpcKotlin.stub
    )
    excludeConfigurations {
        containing(*buildToolConfigurations)
    }
}

dependencies {
    compileOnly(Protobuf.GradlePlugin.lib)
        ?.because("We access the Protobuf Gradle Plugin extension.")
    implementation(project(":base"))
}
