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

import io.spine.tools.code.SourceSetName
import io.spine.tools.code.SourceSetName.Companion.main
import io.spine.tools.code.SourceSetName.Companion.test
import io.spine.tools.compiler.gradle.api.CompilerTaskName
import io.spine.tools.gradle.task.TaskName
import io.spine.tools.gradle.task.TaskWithSourceSetName

/**
 * Names of Gradle tasks defined by the CoreJvm Compiler.
 */
public class CoreJvmCompilerTaskName(value: String, ssn: SourceSetName) :
    TaskWithSourceSetName(value, ssn) {

    public companion object {

        /** Additional cleanup task added to the Gradle lifecycle. */
        @JvmField
        public val preClean: TaskName = PreCleanTaskName()

        /**
         * Obtains the name of the task that merges descriptor set files of the specified
         * source set.
         */
        @JvmStatic
        public fun mergeDescriptorSet(ssn: SourceSetName): TaskName =
            CoreJvmCompilerTaskName("merge${ssn.toInfix()}DescriptorSet", ssn)

        /**
         * Obtains the name of the task that creates Protobuf compiler plugin configuration for
         * the code in the specified source set.
         */
        @JvmStatic
        public fun writePluginConfiguration(ssn: SourceSetName): TaskName =
            CoreJvmCompilerTaskName("write${ssn.toInfix()}PluginConfiguration", ssn)

        /**
         * Obtains the name of the task that creates the `desc.ref` file containing the reference
         * to the descriptor file(s) with the known types from the specified source set.
         */
        @JvmStatic
        public fun writeDescriptorReference(ssn: SourceSetName): TaskName =
            CoreJvmCompilerTaskName("write${ssn.toInfix()}DescriptorReferences", ssn)

        /**
         * Obtains the name of the task that launches the Spine Compiler for the given source set.
         */
        @JvmStatic
        public fun launchSpineCompiler(ssn: SourceSetName): TaskName = CompilerTaskName(ssn)

        /** The name of the task that launches the Spine Compiler for the main source set. */
        @JvmField
        public val launchSpineCompiler: TaskName = launchSpineCompiler(main)

        /**
         * Merges all the known type descriptors of the module into one in the `main` source set.
         */
        @JvmField
        public val mergeDescriptorSet: TaskName = mergeDescriptorSet(main)

        /**
         * Merges all the known type descriptors of the module into one in the `test` source set.
         */
        @JvmField
        public val mergeTestDescriptorSet: TaskName = mergeDescriptorSet(test)
    }
}

/**
 * The `preClean` task which does not depend on a source set name.
 */
private data class PreCleanTaskName(private val value: String = "preClean") : TaskName {
    override fun name(): String = value
}
