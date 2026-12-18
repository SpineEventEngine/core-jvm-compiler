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

@file:JvmName("Projects")

package io.spine.tools.core.jvm.gradle

import io.spine.tools.code.SourceSetName
import io.spine.tools.fs.DirectoryName
import io.spine.tools.fs.DirectoryName.grpc
import io.spine.tools.fs.DirectoryName.java
import io.spine.tools.gradle.project.sourceSet
import io.spine.tools.protobuf.gradle.ProtobufDependencies.sourceSetExtensionName
import io.spine.tools.java.fs.DefaultJavaPaths
import io.spine.tools.gradle.lib.spineExtension
import java.nio.file.Path
import org.gradle.api.Project
import org.gradle.api.file.FileCollection

/**
 * The Maven group to which Spine SDK tool artifacts belong.
 */
public const val SPINE_TOOLS_GROUP: String = "io.spine.tools"

/**
 * Obtains options of the CoreJvm Compiler.
 */
public val Project.coreJvmOptions: CoreJvmOptions
    get() = spineExtension<CoreJvmOptions>()

private val Project.defaultPaths: DefaultJavaPaths
    get() = DefaultJavaPaths.at(projectDir.toPath())

/**
 * Obtains the directory containing proto source code of the specified source set.
 */
public fun Project.protoDir(ss: SourceSetName): Path {
    val sourceSetDir = defaultPaths.src().path().resolve(ss.value)
    return sourceSetDir.resolve(sourceSetExtensionName)
}

/**
 * Obtains a collection of proto files (if any) in the source set with the given name.
 */
public fun Project.protoFiles(ssn: SourceSetName): FileCollection? {
    val sourceSet = sourceSet(ssn)
    val extension = sourceSet.extensions.findByName(sourceSetExtensionName)
    return extension as FileCollection?
}

/**
 * The short name of the directory containing generated Java source code.
 */
public val generatedJavaDirName: DirectoryName = java

/**
 * The short name of the directory containing generated gRPC source code.
 */
public val generatedGrpcDirName: DirectoryName = grpc
