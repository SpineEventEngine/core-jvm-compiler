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

import io.spine.dependency.lib.Protobuf
import io.spine.dependency.local.Base
import io.spine.dependency.local.Validation
import org.gradle.api.tasks.JavaExec

plugins {
    `java-test-fixtures`
}

dependencies {
    // Bring the Protobuf definitions of the shared, proto-only module into this module
    // via the `protobuf()` configuration scope. The rejection throwables for the types
    // declared there are expected to be generated in this module, exactly as if the
    // `rejections.proto` had been declared in this module's own source set.
    protobuf(project(":proto-dependency"))

    // Add Validation Java Runtime because the generated code reference
    // the `ValidatingBuilder` interface even if validation codegen is turned off.
    implementation(Validation.runtime)

    Protobuf.libs.forEach {
        testFixturesImplementation(it)
    }
    testFixturesImplementation(Base.lib)
    testFixturesImplementation(Validation.runtime)
}

tasks.processResources.get().duplicatesStrategy = DuplicatesStrategy.INCLUDE

tasks.findByName("launchSpineCompiler")?.apply { this as JavaExec
    debugOptions {
        enabled.set(false) // Set this option to `true` to enable remote debugging.
        port.set(5566)
        server.set(true)
        suspend.set(true)
    }
}
