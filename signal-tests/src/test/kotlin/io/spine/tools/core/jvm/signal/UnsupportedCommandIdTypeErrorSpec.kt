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

import io.kotest.matchers.string.shouldContain
import io.spine.testing.compiler.acceptingOnly
import io.spine.testing.compiler.assertCompilationError
import io.spine.tools.core.signal.given.command.RepeatedIdCommand
import java.nio.file.Path
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

/**
 * Tests that a command with a target-entity ID field of an unsupported type fails
 * compilation.
 *
 * The exhaustive matrix of supported and unsupported ID types is covered by
 * `SupportedIdTypeSpec` in the `base` module. This suite checks that such a
 * rejection surfaces end-to-end through the signal code generation pipeline.
 *
 * It lives in its own class because each suite runs the pipeline only once
 * (see the `Empty`-ID case in `CommandIdErrorSpec`).
 */
@DisplayName("`CommandTargetReaction` should")
internal class UnsupportedCommandIdTypeErrorSpec {

    companion object : SignalPluginTestSetup()

    @Test
    fun `reject the target-entity ID field of a 'repeated' type`(@TempDir projectDir: Path) {
        val descriptor = RepeatedIdCommand.getDescriptor()
        val (error, _) = assertCompilationError {
            runPipeline(projectDir, acceptingOnly(descriptor))
        }
        error.message.let {
            it shouldContain "${descriptor.fullName}.telescope"
            it shouldContain "repeated string"
            it shouldContain "is not supported"
        }
    }
}
