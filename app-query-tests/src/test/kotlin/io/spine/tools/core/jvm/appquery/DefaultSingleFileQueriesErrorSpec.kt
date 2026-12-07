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

package io.spine.tools.core.jvm.appquery

import io.kotest.matchers.string.shouldNotContain
import io.spine.testing.compiler.acceptingOnly
import io.spine.testing.compiler.assertCompilationError
import io.spine.tools.core.jvm.ADD_MULTIPLE_FILES
import io.spine.tools.core.jvm.CHANGE_MULTIPLE_FILES
import io.spine.tools.core.jvm.appquery.given.DefaultSingleFileQueriesProto
import io.spine.tools.core.jvm.shouldReportSingleFile
import java.nio.file.Path
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

/**
 * Tests that a file of Application Queries which does not set `java_multiple_files`
 * fails compilation, as the option is `false` by default.
 *
 * @see SingleFileQueriesErrorSpec
 */
@DisplayName("`QueryMultipleFilesReaction` should")
internal class DefaultSingleFileQueriesErrorSpec {

    companion object : AppQueryPluginTestSetup()

    @Test
    fun `reject a file of Application Queries without 'java_multiple_files'`(
        @TempDir projectDir: Path
    ) {
        val file = DefaultSingleFileQueriesProto.getDescriptor()
        val (error, _) = assertCompilationError {
            runPipeline(projectDir, acceptingOnly(file))
        }
        // There is no option to point at, so the error refers to the beginning of the file.
        error.shouldReportSingleFile(
            place = "${file.name}:1:1: ",
            kind = "Application Queries",
            reason = "The Java class of a message declaring an Application Query" +
                    " must be a top-level class.",
            fix = ADD_MULTIPLE_FILES
        )
        // The file has no option to change.
        error.message shouldNotContain CHANGE_MULTIPLE_FILES
    }
}
