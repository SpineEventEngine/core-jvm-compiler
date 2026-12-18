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
import io.spine.dependency.lib.JavaX

plugins {
    `java-library`
}

spine {
    coreJvm {
        annotation {
            types {
                internal.set("io.spine.test.annotation.Private")
                experimental.set("io.spine.test.annotation.Attempt")
                beta.set("io.spine.test.annotation.CustomBeta")
                spi.set("io.spine.test.annotation.ServiceProviderInterface")
            }
            internalClassPatterns.addAll(listOf(
                ".*OrBuilder", // Classes ending with `OrBuilder`.
                ".*Proto",     // Classes ending with `Proto`.
                ".*\\.complex\\..*" // Classes that have `.complex.` in their qualified name.
            ))
            internalMethodNames.addAll(listOf(
                "newBuilderForType",
                "parseFrom",
                "parseDelimitedFrom",
                "getSerializedSize",
                "internalGetValueMap"
            ))
        }
    }
}

dependencies {
    val customAnnotations = project(":custom-annotations")
    compileOnlyApi(JavaX.annotations)

    testImplementation(platform(Grpc.bom))
    testImplementation(Grpc.stub)
    testImplementation(Grpc.protobuf)
    testImplementation(customAnnotations)

    spineCompiler(customAnnotations)
}

spine {
    coreJvm {
        grpc {
            enabled.set(true)
        }
    }
}

tasks.findByName("launchTestSpineCompiler")?.apply { this as JavaExec
    debugOptions {
        enabled.set(false) // Set this option to `true` to enable remote debugging.
        port.set(5566)
        server.set(true)
        suspend.set(true)
    }
}
