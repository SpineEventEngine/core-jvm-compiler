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
import io.spine.tools.core.jvm.gradle.module.ModuleKind
import io.spine.tools.core.jvm.gradle.module.ModuleOptions
import io.spine.tools.core.jvm.gradle.settings.CoreJvmCompilerSettings
import io.spine.tools.java.fs.DefaultJavaPaths
import org.gradle.api.Action
import org.gradle.api.Project
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Nested

/**
 * Code generation options exposed in a project with CoreJvm Compiler Gradle plugin applied.
 */
public abstract class CoreJvmOptions {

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
     * The options for the module to which the CoreJvm Gradle Plugin is applied.
     */
    @get:Nested
    public abstract val module: ModuleOptions

    init {
        initConventions()
    }

    private fun initConventions() {
        style.convention(javaCodeStyleDefaults())
    }

    /**
     * Injects the dependency to the given project.
     *
     * Once the project is evaluated, it gets the libraries selected by
     * the [kind][ModuleOptions.kind] of the module, even if the build script
     * does not configure the [module].
     */
    public fun injectProject(project: Project) {
        this.compiler = CoreJvmCompilerSettings(project)
        project.afterEvaluate {
            module.addDependencies()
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
     * Applies the given action for `module` options.
     */
    public fun module(action: Action<ModuleOptions>) {
        action.execute(module)
    }

    /**
     * Makes this module a server, which is the default.
     *
     * This is a shortcut for setting [module.kind][ModuleOptions.kind]
     * to [ModuleKind.SERVER].
     */
    public fun server() {
        module.kind.set(ModuleKind.SERVER)
    }

    /**
     * Makes this module a client.
     *
     * This is a shortcut for setting [module.kind][ModuleOptions.kind]
     * to [ModuleKind.CLIENT].
     */
    public fun client() {
        module.kind.set(ModuleKind.CLIENT)
    }

    /**
     * Makes this module a Proto Model, which declares Protobuf types and utilities for them.
     *
     * This is a shortcut for setting [module.kind][ModuleOptions.kind]
     * to [ModuleKind.PROTO_MODEL].
     */
    public fun protoModel() {
        module.kind.set(ModuleKind.PROTO_MODEL)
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
