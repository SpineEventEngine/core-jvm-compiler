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

import io.spine.dependency.local.Base
import io.spine.gradle.repo.standardToSpineSdk

buildscript {

    // NOTE: this file is copied from the root project in the test setup.
    apply(from = "$rootDir/test-env.gradle")
    apply(from = "${extra["enclosingRootDir"]}/version.gradle.kts")

    standardSpineSdkRepositories()

    // Gradle pins `org.jetbrains:annotations` on a build script classpath to the version
    // its embedded Kotlin uses (`strictly 13.0`), while `kotlinx-coroutines`, brought by
    // the Compiler plugin, requests a later one. Forcing the pinned version resolves
    // the conflict.
    configurations.classpath {
        resolutionStrategy.force("org.jetbrains:annotations:13.0")
    }

    val coreJvmCompilerVersion: String by extra
    dependencies {
        io.spine.dependency.lib.Protobuf.libs.forEach { classpath(it) }

        // Exclude `guava:18.0` as a transitive dependency by Protobuf Gradle plugin.
        classpath(io.spine.dependency.lib.Protobuf.GradlePlugin.lib) {
            exclude(group = "com.google.guava")
        }
        classpath(io.spine.dependency.local.Compiler.pluginLib)
        // The `CoreJvmCompiler` object of `config` does not know this artifact yet.
        classpath("io.spine.tools:core-jvm-gradle-plugin:$coreJvmCompilerVersion")
    }
}

plugins {
    java
    `java-test-fixtures`
}

allprojects {
    group = "io.spine.test"
    version = "3.14"
}

subprojects {

    apply(plugin = "java")

    apply(from = "$rootDir/test-env.gradle")
    val enclosingRootDir: String by extra
    apply {
        plugin("com.google.protobuf")
        from("${enclosingRootDir}/version.gradle.kts")
    }

    repositories.standardToSpineSdk()
    configurations.all {
        resolutionStrategy {
            // Floor artifacts (e.g. `Base.lib`) drag the pre-refresh Protobuf
            // runtime transitively, while codegen runs at the refreshed
            // version; the runtime must not be older than the gencode.
            force(io.spine.dependency.lib.Protobuf.javaLib)
        }
    }

    // The `proto-dependency` module emulates a shared, proto-only module. It only exposes its
    // Protobuf sources (via the Protobuf Gradle plugin) so that they can be consumed through the
    // `protobuf()` configuration scope. It deliberately does not apply the CoreJvm Compiler, so
    // that it neither runs code generation itself nor exports the well-known and Spine option
    // types to its consumers (which would clash with the consumer's own copies).
    if (name != "proto-dependency") {
        apply(plugin = "io.spine.core-jvm")

        dependencies {
            implementation(Base.lib)
        }
    }
}
