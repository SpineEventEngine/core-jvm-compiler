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

package io.spine.tools.core.jvm.signal

import io.kotest.matchers.collections.shouldContainExactly
import io.spine.tools.compiler.jvm.render.ImplementInterface
import io.spine.tools.core.jvm.field.AddFieldClass
import io.spine.tools.core.jvm.gradle.settings.CoreJvmCompilerSettings
import java.io.File
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

/**
 * This is a test suite for [io.spine.tools.core.jvm.gradle.settings.SignalSettings] class
 * which belongs to the `base` module.
 *
 * We have this test suite in another module to check the correctness of default settings
 * specified as strings against classes of this module.
 */
@DisplayName("`SignalSettings` should")
internal class SignalSettingsSpec {

    private lateinit var compilerSettings: CoreJvmCompilerSettings

    @BeforeEach
    fun createProject(@TempDir projectDir: File) {
        val project = ProjectBuilder.builder().withProjectDir(projectDir).build()
        compilerSettings = CoreJvmCompilerSettings(project)
    }

    @Test
    fun `provide default actions for command messages`() {
        compilerSettings.commands.toProto().actions.actionMap.keys shouldContainExactly setOf(
            ImplementInterface::class.java.name,
        )
    }

    @Test
    fun `provide default actions for event messages`() {
        compilerSettings.events.toProto().actions.actionMap.keys shouldContainExactly setOf(
            ImplementInterface::class.java.name,
            AddFieldClass::class.java.name
        )
    }

    @Test
    fun `provide default actions for rejection messages`() {
        compilerSettings.rejections.toProto().actions.actionMap.keys shouldContainExactly setOf(
            ImplementInterface::class.java.name,
            AddFieldClass::class.java.name
        )
    }
}
