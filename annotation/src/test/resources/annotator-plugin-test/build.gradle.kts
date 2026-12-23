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
import io.spine.dependency.local.Base
import io.spine.gradle.repo.standardToSpineSdk
import org.gradle.api.tasks.JavaExec
import org.gradle.kotlin.dsl.invoke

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
        plugin("io.spine.core-jvm")
        from("${enclosingRootDir}/version.gradle.kts")
    }

    repositories.standardToSpineSdk()

    configurations {
        all {
            resolutionStrategy {
                force(
                    Base.lib,
                )
            }
        }
    }

    tasks.findByName("launchSpineCompiler")?.apply { this as JavaExec
        debugOptions {
            enabled.set(false) // Set this option to `true` to enable remote debugging.
            port.set(5566)
            server.set(true)
            suspend.set(true)
        }
    }

    dependencies {
        implementation(Base.lib)
        implementation(platform(Grpc.bom))
        implementation(Grpc.stub)
        implementation(Grpc.protobuf)
    }

    sourceSets {
        main {
            java.srcDirs("$projectDir/generated/main/java", "$projectDir/generated/main/spine")
            resources.srcDir("$projectDir/generated/main/resources")
        }
    }
}
