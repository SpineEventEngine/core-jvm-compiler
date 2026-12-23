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

import io.kotest.matchers.string.shouldContain
import io.spine.base.AggregateState
import io.spine.base.EntityState
import io.spine.base.ProcessManagerState
import io.spine.base.ProjectionState
import io.spine.tools.core.jvm.entity.EntityPluginTestSetup.Companion.java
import io.spine.tools.java.reference
import java.nio.file.Path
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

@DisplayName("`ImplementEntityState` action should")
class ImplementEntityStateSpec {

    companion object : EntityPluginTestSetup() {

        @BeforeAll
        @JvmStatic
        fun setup(@TempDir projectDir: Path) {
            runPipeline(projectDir)
        }
    }

    @Test
    fun `use 'AggregateState' interface for 'AGGREGATE' kind`() {
        val sourceFile = file("Employee".java)
        sourceFile.code().shouldContain(AggregateState::class.java.reference)
    }

    @Test
    fun `use 'ProjectionState' interface for 'PROJECTION' kind`() {
        val sourceFile = file("Organization".java)
        sourceFile.code().shouldContain(ProjectionState::class.java.reference)
    }

    @Test
    fun `use 'ProcessManagerState' interface for 'PROCESS_MANAGER' kind`() {
        val sourceFile = file("Transition".java)
        sourceFile.code().shouldContain(ProcessManagerState::class.java.reference)
    }

    @Test
    fun `use 'EntityState' interface for 'ENTITY' kind`() {
        val sourceFile = file("Blob".java)
        sourceFile.code().shouldContain(EntityState::class.java.reference)
    }
}
