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

plugins {
    java
    id("io.spine.core-jvm")
}

dependencies {
    spineCompiler(project(":factories"))
    testImplementation(project(":factories"))
}

spine {
    coreJvm {
        compiler {
            val actionStubs = "io.spine.tools.core.jvm.mgroup.given"
            val methodAction = "$actionStubs.AddOwnTypeMethod"
            val nestedClassAction = "$actionStubs.NestClassAction"

            val msgGroupStubs = "io.spine.test.tools.core.jvm.stubs"
            forMessages(by().suffix("documents.proto")) {
                markAs("$msgGroupStubs.DocumentMessage")
            }

            forMessages(by().infix("spine/tools/core/jvm/stub/prefix_generation")) {
                markAs("$msgGroupStubs.PrefixedMessage")
                useAction(methodAction)
                useAction(nestedClassAction)
            }

            forMessages(by().suffix("suffix_generation_test.proto")) {
                markAs("$msgGroupStubs.SuffixedMessage")
                useAction(methodAction)
                useAction(nestedClassAction)
            }

            forMessages(by().regex(".*regex.*test.*")) {
                markAs("$msgGroupStubs.RegexedMessage")
                useAction(methodAction)
                useAction(nestedClassAction)
            }

            forMessages(by().regex(".*multi.*factory.*test.*")) {
                useAction(methodAction)
            }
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
