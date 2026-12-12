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

package io.spine.tools.core.jvm.routing.processor

import com.google.auto.service.AutoService
import com.google.common.collect.ImmutableSet
import com.google.devtools.ksp.processing.SymbolProcessorProvider
import com.google.protobuf.MessageOrBuilder
import com.tschuchort.compiletesting.JvmCompilationResult
import com.tschuchort.compiletesting.KotlinCompilation
import com.tschuchort.compiletesting.SourceFile
import com.tschuchort.compiletesting.SourceFile.Companion.java
import com.tschuchort.compiletesting.SourceFile.Companion.kotlin
import com.tschuchort.compiletesting.configureKsp
import io.spine.annotation.Generated
import io.spine.base.CommandMessage
import io.spine.core.EventContext
import io.spine.given.devices.Device
import io.spine.logging.WithLogging
import io.spine.logging.testing.tapConsole
import io.spine.server.route.Route
import io.spine.validation.ValidatingBuilder
import java.io.File
import org.gradle.api.JavaVersion
import org.intellij.lang.annotations.Language
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi

/**
 * Creates a compilation of Java and Kotlin sources that runs KSP with the given processors.
 *
 * The classpath of the compilation contains the Spine libraries, the classes of
 * this module, and the Protobuf code generated for the `given.devices` proto package.
 *
 * @param providers The providers of the KSP processors to run.
 * @param withServer Tells if the classpath includes the CoreJvm server.
 */
@OptIn(ExperimentalCompilerApi::class) // For `KotlinCompilation` and its results.
internal fun newCompilation(
    vararg providers: SymbolProcessorProvider,
    withServer: Boolean = true
): KotlinCompilation {
    val serverClasses = if (withServer) setOf(Route::class.java) else emptySet()
    val dependencyJars = (setOf(
        javax.annotation.Generated::class.java, // JavaX annotations are used by gRPC.
        Generated::class.java, // Spine Annotations
        AutoService::class.java,
        ImmutableSet::class.java, // Guava, exposed by the server API.
        MessageOrBuilder::class.java, // Protobuf
        CommandMessage::class.java, // Base
        WithLogging::class.java, // Logging library.
        ValidatingBuilder::class.java, // Validation runtime
        EventContext::class.java, // CoreJava.core
        RouteProcessorProvider::class.java, // The KSP processors of this module.
        Device::class.java // Compiled protos
    ) + serverClasses).map { it.classpathFile() }

    return KotlinCompilation().apply {
        jvmTarget = JavaVersion.VERSION_17.toString()
        javaPackagePrefix = "io.spine.routing.given"
        configureKsp {
            symbolProcessorProviders += providers
        }
        classpaths = classpaths + dependencyJars
    }
}

/**
 * Obtains the path to the classpath element that contains the receiver class.
 */
internal fun Class<*>.classpathFile(): File = File(protectionDomain.codeSource.location.path)

/**
 * The package directory is `io/spine/given/devices/` which matches the options of
 * proto types defined under `test/proto/given/devices/`.
 */
@Suppress("TopLevelPropertyNaming")
private const val packageDir = "io/spine/given/devices"

/**
 * Creates an instance of [SourceFile] with the Java file containing the class
 * with the specified name and contents.
 */
internal fun javaFile(
    simpleClassName: String,
    @Language("java") contents: String
): SourceFile = java(
    name = "$packageDir/${simpleClassName}.java",
    contents = contents,
    trimIndent = true
)

/**
 * Creates an instance of [SourceFile] with the Kotlin file containing the class
 * with the specified name and contents.
 */
internal fun kotlinFile(
    simpleClassName: String,
    @Language("kotlin") contents: String
): SourceFile = kotlin(
    name = "$packageDir/${simpleClassName}.kt",
    contents = contents,
    trimIndent = true
)

/**
 * Performs compilation with redirected console output.
 *
 * @see io.spine.logging.testing.ConsoleTap.install
 * @see tapConsole
 */
@OptIn(ExperimentalCompilerApi::class) // For `KotlinCompilation` and its results.
internal fun KotlinCompilation.compileSilently(): JvmCompilationResult {
    lateinit var result: JvmCompilationResult
    tapConsole {
        result = compile()
    }
    return result
}
