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

package io.spine.tools.core.jvm.gradle

import io.spine.tools.meta.LazyDependency
import io.spine.tools.meta.LazyMeta
import io.spine.tools.meta.MavenArtifact
import io.spine.tools.meta.Module

/**
 * Provides dependencies of this module stored in resources by Artifact Meta Gradle plugin.
 *
 * See `artifactMeta/addDependencies` in `build.gradle.kts` of this module.
 */
internal object Meta : LazyMeta(Module(SPINE_TOOLS_GROUP, "core-jvm-base"))

/**
 * Dependencies on the CoreJvm Library.
 */
internal object CoreJvm {

    /**
     * The group of the CoreJvm Library artifacts other than the test libraries.
     */
    private const val libraryGroup = "io.spine"

    private fun dependency(artifact: String, group: String = libraryGroup) =
        LazyDependency(Meta, Module(group, artifact))

    /**
     * The artifact with the types shared by the [server] and the [client].
     */
    internal val core = dependency("spine-core")

    /**
     * The CoreJvm Server artifact.
     */
    internal val server = dependency("spine-server")

    /**
     * The CoreJvm Client artifact.
     */
    internal val client = dependency("spine-client")

    /**
     * The test library for the users of the [server].
     */
    internal val serverTestLib = dependency("server-testlib", SPINE_TOOLS_GROUP)

    /**
     * The test library for the users of the [client].
     */
    internal val clientTestLib = dependency("client-testlib", SPINE_TOOLS_GROUP)
}

/**
 * The dependency on the base test library of Spine, which does not depend on CoreJvm.
 */
internal object TestLib {

    /**
     * The test library artifact.
     */
    internal val lib = LazyDependency(Meta, Module(SPINE_TOOLS_GROUP, "base-testlib"))
}

/**
 * Dependencies on Spine Compiler.
 */
public object Compiler {

    /**
     * The dependency on the Compiler's Gradle plugin.
     */
    public val pluginLib: LazyDependency =
        LazyDependency(Meta, Module(SPINE_TOOLS_GROUP, "compiler-gradle-plugin"))
}

/**
 * Dependencies on the CoreJvm Compiler.
 */
public object CoreJvmCompiler {

    /**
     * The module of the published fat JAR with the Spine Compiler plugins.
     */
    public val fatJar: Module = Module(SPINE_TOOLS_GROUP, "core-jvm-plugins")

    /**
     * The module of the published CoreJvm Gradle Plugin.
     */
    public val gradlePlugin: Module = Module(SPINE_TOOLS_GROUP, "core-jvm-gradle-plugin")

    /**
     * The artifact of the published fat JAR.
     */
    public fun fatJar(version: String): MavenArtifact =
       MavenArtifact(fatJar.group, fatJar.name, version)

    /**
     * The artifact of the published CoreJvm Gradle Plugin.
     */
    public fun gradlePlugin(version: String): MavenArtifact =
        MavenArtifact(gradlePlugin.group, gradlePlugin.name, version)
}
