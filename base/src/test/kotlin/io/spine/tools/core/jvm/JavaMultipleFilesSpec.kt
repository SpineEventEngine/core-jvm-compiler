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

package io.spine.tools.core.jvm

import io.kotest.matchers.string.shouldNotContain
import io.spine.testing.compiler.assertCompilationError
import io.spine.tools.compiler.ast.Option
import io.spine.tools.compiler.ast.ProtoFileHeader
import io.spine.tools.compiler.ast.file
import io.spine.tools.compiler.ast.protoFileHeader
import io.spine.tools.compiler.jvm.file.javaMultipleFiles
import io.spine.tools.compiler.value.packedFalse
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow

/**
 * Tests [checkJavaMultipleFiles] on file headers built in code.
 *
 * Unlike the headers of the parsed files, these headers have no source positions,
 * so the error cannot point at the option even when the file sets it.
 */
@DisplayName("`checkJavaMultipleFiles` should")
internal class JavaMultipleFilesSpec {

    @Test
    fun `accept a file which sets 'java_multiple_files' to 'true'`() {
        assertDoesNotThrow {
            headerWith(javaMultipleFiles).check()
        }
    }

    @Test
    fun `refer to the beginning of the file if the position of the option is unknown`() {
        val singleFile = javaMultipleFiles.toBuilder()
            .setValue(packedFalse)
            .build()
        val (error, _) = assertCompilationError {
            headerWith(singleFile).check()
        }
        error.shouldReportSingleFile(
            place = "$PATH:1:1: ",
            kind = KIND,
            reason = REASON,
            fix = CHANGE_MULTIPLE_FILES
        )
        // Adding the option would duplicate the one already set by the file.
        error.message shouldNotContain ADD_MULTIPLE_FILES
    }

    @Test
    fun `ask to add 'java_multiple_files' if the file does not set it`() {
        val (error, _) = assertCompilationError {
            headerWith().check()
        }
        error.shouldReportSingleFile(
            place = "$PATH:1:1: ",
            kind = KIND,
            reason = REASON,
            fix = ADD_MULTIPLE_FILES
        )
        // The file has no option to change.
        error.message shouldNotContain CHANGE_MULTIPLE_FILES
    }

    private companion object {

        /**
         * The path of the checked file.
         *
         * `Compilation.error` prints a relative path with the name separator of the platform,
         * so the path has no directories to read the same on all platforms.
         */
        const val PATH = "stub_events.proto"
        const val KIND = "events"
        const val REASON = "The Java class of an event must be a top-level class."

        fun headerWith(vararg options: Option): ProtoFileHeader = protoFileHeader {
            file = file { path = PATH }
            option.addAll(options.toList())
        }

        fun ProtoFileHeader.check() = checkJavaMultipleFiles(kind = KIND, reason = REASON)
    }
}
