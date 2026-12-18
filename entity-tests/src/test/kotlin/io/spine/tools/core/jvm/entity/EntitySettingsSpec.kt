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

package io.spine.tools.core.jvm.entity

import io.kotest.matchers.collections.shouldContainExactly
import io.spine.tools.core.jvm.entity.column.AddColumnClass
import io.spine.tools.core.jvm.entity.query.AddQuerySupport
import io.spine.tools.core.jvm.field.AddFieldClass
import io.spine.tools.core.jvm.gradle.settings.CoreJvmCompilerSettings
import io.spine.tools.core.jvm.settings.Entities
import io.spine.tools.java.reference
import java.io.File
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

/**
 * This is a test suite for [io.spine.tools.core.jvm.gradle.settings.EntitySettings] class
 * which belongs to `base` module.
 *
 * We have this test suite in another module to check the correctness of default settings
 * specified as strings against classes of this module.
 */
@DisplayName("`EntitySettings` should")
internal class EntitySettingsSpec {

    private lateinit var settings: Entities

    @BeforeEach
    fun createProject(@TempDir projectDir: File) {
        val project = ProjectBuilder.builder().withProjectDir(projectDir).build()
        val compilerSettings = CoreJvmCompilerSettings(project)
        settings = compilerSettings.entities.toProto()
    }

    @Test
    fun `provide default actions`() {
        settings.actions.actionMap.keys shouldContainExactly setOf(
            AddColumnClass::class.java.reference,
            AddFieldClass::class.java.reference,
            AddQuerySupport::class.java.reference,
            ImplementEntityState::class.java.reference,
        )
    }
}
