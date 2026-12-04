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

import io.kotest.matchers.string.shouldNotContain
import io.spine.testing.compiler.acceptingOnly
import io.spine.testing.compiler.assertCompilationError
import io.spine.tools.core.jvm.ADD_MULTIPLE_FILES
import io.spine.tools.core.jvm.CHANGE_MULTIPLE_FILES
import io.spine.tools.core.jvm.placeOf
import io.spine.tools.core.jvm.shouldReportSingleFile
import io.spine.tools.core.signal.given.command.SingleFileCommandsProto
import java.nio.file.Path
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

/**
 * Tests that a file of commands which sets `java_multiple_files` to `false`
 * fails compilation.
 *
 * @see DefaultSingleFileEventsErrorSpec
 */
@DisplayName("`SignalMultipleFilesReaction` should")
internal class SingleFileCommandsErrorSpec {

    companion object : SignalPluginTestSetup()

    @Test
    fun `reject a file of commands with 'java_multiple_files' set to 'false'`(
        @TempDir projectDir: Path
    ) {
        val file = SingleFileCommandsProto.getDescriptor()
        val (error, _) = assertCompilationError {
            runPipeline(projectDir, acceptingOnly(file))
        }
        error.shouldReportSingleFile(
            place = file.placeOf("option java_multiple_files = false;"),
            kind = "commands",
            reason = "The Java class of a command must be a top-level class.",
            fix = CHANGE_MULTIPLE_FILES
        )
        // Adding the option would duplicate the one already set by the file.
        error.message shouldNotContain ADD_MULTIPLE_FILES
    }
}
