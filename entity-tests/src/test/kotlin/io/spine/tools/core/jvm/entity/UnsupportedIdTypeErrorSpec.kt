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
import io.spine.testing.compiler.acceptingOnly
import io.spine.testing.compiler.assertCompilationError
import io.spine.tools.core.jvm.entity.given.RepeatedIdEntity
import java.nio.file.Path
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

/**
 * Tests that an entity state with an ID field of an unsupported type fails compilation.
 *
 * The exhaustive matrix of supported and unsupported ID types is covered by
 * `SupportedIdTypeSpec` in the `base` module. This suite checks that such a
 * rejection surfaces end-to-end through the entity-state code generation pipeline.
 *
 * It lives in its own class because each suite runs the pipeline only once
 * (see the `Empty`-ID case in `IdFieldErrorSpec`).
 */
@DisplayName("`EntityStateIdReaction` should")
internal class UnsupportedIdTypeErrorSpec {

    companion object : EntityPluginTestSetup()

    @Test
    fun `reject a 'repeated' ID field`(@TempDir projectDir: Path) {
        val descriptor = RepeatedIdEntity.getDescriptor()
        val (error, _) = assertCompilationError {
            runPipeline(projectDir, acceptingOnly(descriptor))
        }
        error.message.let {
            it shouldContain "${descriptor.fullName}.id"
            it shouldContain "repeated string"
            it shouldContain "is not supported"
        }
    }
}
