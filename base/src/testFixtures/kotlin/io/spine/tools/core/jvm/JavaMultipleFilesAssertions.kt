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

import io.kotest.matchers.string.shouldContain
import io.spine.tools.compiler.Compilation

/**
 * Asserts that this error reports a file that does not set
 * the `java_multiple_files` option to `true`.
 *
 * The error is reported by [checkJavaMultipleFiles].
 *
 * @param place The place of the error in the file, in the format of [placeOf].
 * @param kind The kind of the file, in plural, as it appears in the error, such as `"commands"`.
 * @param reason The sentence of the error telling why the Java classes must be top-level.
 * @param fix The sentence of the error telling how to fix the file.
 */
fun Compilation.Error.shouldReportSingleFile(
    place: String,
    kind: String,
    reason: String,
    fix: String
) {
    message.let {
        it shouldContain place
        it shouldContain "The file matches the file patterns of $kind"
        it shouldContain "does not set the `java_multiple_files` option to `true`"
        it shouldContain reason
        it shouldContain fix
    }
}

/**
 * The fix suggested for a file which sets the `java_multiple_files` option to `false`.
 */
const val CHANGE_MULTIPLE_FILES: String =
    "Please change the value of the `java_multiple_files` option to `true`."

/**
 * The fix suggested for a file which does not set the `java_multiple_files` option.
 */
const val ADD_MULTIPLE_FILES: String =
    "Please add `option java_multiple_files = true;` to the file."
