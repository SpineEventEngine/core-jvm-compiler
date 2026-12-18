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

package io.spine.tools.core.jvm.gradle.settings

import io.kotest.matchers.shouldBe
import io.spine.tools.core.jvm.comparable.action.AddComparator
import io.spine.tools.core.jvm.comparable.action.AddCompareTo
import io.spine.tools.core.jvm.comparable.action.ImplementComparable
import io.spine.tools.core.jvm.settings.noParameter
import io.spine.tools.kotlin.reference
import java.io.File
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

/**
 * This is a test suite for [ComparableSettings] class, which belongs
 * to the `base` module.
 *
 * We test it here to check the correctness of default settings specified
 * as strings against classes of this module.
 */
@DisplayName("`ComparableSettings` should")
internal class ComparableSettingsSpec {

    @Test
    fun `provide default action class names`(@TempDir projectDir: File) {
        val project = ProjectBuilder.builder().withProjectDir(projectDir).build()
        val settings = ComparableSettings(project)

        val expected = mapOf(
            ImplementComparable::class.reference to noParameter,
            AddComparator::class.reference to noParameter,
            AddCompareTo::class.reference to noParameter,
        )

        settings.actions().actionMap shouldBe expected
        settings.toProto().actions.actionMap shouldBe expected
    }
}
