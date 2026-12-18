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

import io.kotest.matchers.shouldBe
import io.spine.tools.code.SourceSetName
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`CoreJvmCompilerTaskName` should provide the name of")
internal class CoreJvmCompilerTaskNameSpec {

    private val test = SourceSetName.test

    @Test
    fun `the 'preClean' task`() {
        CoreJvmCompilerTaskName.preClean.name() shouldBe "preClean"
    }

    @Test
    fun `the descriptor set merging task`() {
        CoreJvmCompilerTaskName.mergeDescriptorSet.name() shouldBe
                "mergeDescriptorSet"
        CoreJvmCompilerTaskName.mergeDescriptorSet(test).name() shouldBe
                CoreJvmCompilerTaskName.mergeTestDescriptorSet.name()
    }

    @Test
    fun `the plugin configuration task`() {
        CoreJvmCompilerTaskName.writePluginConfiguration(test).name() shouldBe
                "writeTestPluginConfiguration"
    }

    @Test
    fun `the descriptor reference task`() {
        CoreJvmCompilerTaskName.writeDescriptorReference(test).name() shouldBe
                "writeTestDescriptorReferences"
    }

    @Test
    fun `the compiler launch task`() {
        CoreJvmCompilerTaskName.launchSpineCompiler.name() shouldBe
                CoreJvmCompilerTaskName.launchSpineCompiler(SourceSetName.main).name()
    }
}
