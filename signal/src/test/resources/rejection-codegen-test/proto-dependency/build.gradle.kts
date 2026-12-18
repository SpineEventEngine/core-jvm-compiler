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

import com.google.protobuf.gradle.ProtobufExtension
import io.spine.dependency.lib.Protobuf

// A shared, proto-only module. It only declares Protobuf types and is consumed by `sub-module`
// through the `protobuf()` configuration scope. The `java` and `com.google.protobuf` plugins are
// applied by the root `subprojects` block. Unlike the other modules, it does not apply the
// `io.spine.core-jvm` plugin, so that it stays a plain Protobuf producer and does not export the
// well-known or Spine option types to its consumers (which would clash with the consumer's own).

// Configure the `protoc` executable, which the `io.spine.core-jvm` plugin would otherwise set up.
configure<ProtobufExtension> {
    protoc {
        artifact = Protobuf.compiler
    }
}

dependencies {
    // The Protobuf runtime is needed to compile the Java code generated from this module's
    // own `.proto` file. Spine Base is intentionally not used here (see the note above).
    implementation(Protobuf.javaLib)
}
