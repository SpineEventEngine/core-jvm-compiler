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

import io.spine.tools.compiler.jvm.style.JavaCodeStyle
import io.spine.tools.compiler.jvm.style.javaCodeStyleDefaults
import io.spine.tools.core.jvm.gradle.settings.CoreJvmCompilerSettings
import io.spine.tools.java.fs.DefaultJavaPaths
import io.spine.tools.meta.LazyDependency
import org.gradle.api.Action
import org.gradle.api.Project
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Nested

/**
 * Code generation options exposed in a project with CoreJvm Compiler Gradle plugin applied.
 */
public abstract class CoreJvmOptions {

    /**
     * The project to which the CoreJvm Gradle Plugin is applied.
     */
    private lateinit var project: Project

    /**
     * Options for adding API level annotations to the generated code.
     */
    @get:Nested
    public abstract val annotation: AnnotationSettings

    /**
     * Code generation settings related to specific kinds of messages and their validation.
     */
    @JvmField
    public var compiler: CoreJvmCompilerSettings? = null

    /**
     * Code style settings for the generated Java code.
     */
    public abstract val style: Property<JavaCodeStyle>

    /**
     * The absolute paths to directories to delete on the `preClean` task.
     */
    @JvmField
    public var tempArtifactDirs: List<String> = ArrayList()

    /**
     * The version of the CoreJvm library added by [server] and [client].
     *
     * Use it for adding other artifacts of the library.
     * This version differs from the version of the CoreJvm Gradle Plugin.
     */
    public val libraryVersion: String
        get() = CoreJvm.version

    init {
        initConventions()
    }

    private fun initConventions() {
        style.convention(javaCodeStyleDefaults())
    }

    /**
     * Sets the project to which the CoreJvm Gradle Plugin is applied.
     *
     * Must be called before [server], [client], or [compiler] is used.
     */
    public fun injectProject(project: Project) {
        this.project = project
        this.compiler = CoreJvmCompilerSettings(project)
    }

    /**
     * Adds the CoreJvm server to the `implementation` configuration of the project, and
     * the test library for servers to `testImplementation`.
     *
     * The server exposes the API of the client, so there is no need to call [client] too.
     *
     * @see libraryVersion
     */
    public fun server() {
        addDependencies(CoreJvm.server, CoreJvm.serverTestLib)
    }

    /**
     * Adds the CoreJvm client to the `implementation` configuration of the project, and
     * the test library for clients to `testImplementation`.
     *
     * @see libraryVersion
     */
    public fun client() {
        addDependencies(CoreJvm.client, CoreJvm.clientTestLib)
    }

    private fun addDependencies(library: LazyDependency, testLibrary: LazyDependency) {
        project.dependencies.run {
            add("implementation", library.artifact.coordinates)
            add("testImplementation", testLibrary.artifact.coordinates)
        }
    }

    /**
     * Applies the given action for `compiler` options.
     */
    public fun annotation(action: Action<AnnotationSettings>) {
        action.execute(annotation)
    }

    /**
     * Applies the given action for `compiler` options.
     */
    public fun compiler(action: Action<CoreJvmCompilerSettings>) {
        action.execute(compiler!!)
    }

    /**
     * Configures the `generateAnnotations` closure.
     */
    @Suppress("unused")
    public fun generateAnnotations(action: Action<in AnnotationSettings>) {
        action.execute(annotation)
    }

    public companion object {

        /**
         * The name of the extension, as it appears in a Gradle build script.
         */
        public const val NAME: String = "coreJvm"

        /**
         * Obtains the extension name of the plugin.
         */
        @JvmStatic
        public fun name(): String {
            return NAME
        }

        @JvmStatic
        public fun def(project: Project): DefaultJavaPaths {
            return DefaultJavaPaths.at(project.projectDir)
        }
    }
}
