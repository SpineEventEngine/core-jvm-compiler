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

@file:JvmName("JavaMultipleFiles")

package io.spine.tools.core.jvm

import io.spine.annotation.Internal
import io.spine.tools.compiler.Compilation
import io.spine.tools.compiler.ast.ProtoFileHeader
import io.spine.tools.compiler.ast.find
import io.spine.tools.compiler.jvm.JavaFileOptionNames.JAVA_MULTIPLE_FILES
import io.spine.tools.compiler.jvm.javaMultipleFiles

/**
 * Reports a compilation error if the file with this header does not set
 * the `java_multiple_files` option to `true`.
 *
 * Unless the option is `true`, the Java classes of the top-level messages of the file
 * are nested in the outer Java class of the file. Plugins call this function for the files
 * whose messages must have top-level Java classes.
 *
 * Call this function only for a file matching the file patterns of the given [kind],
 * because the error says that the file matches them.
 *
 * If the file sets the option, the error asks to change its value to `true`, and refers to
 * the option when its position in the file is known. Otherwise, the option is `false`
 * by default and there is no declaration to point at, so the error refers to the beginning
 * of the file and asks to add the option.
 *
 * The error stops the compilation, so the code after the call does not run if the file
 * does not set the option to `true`.
 *
 * ## Example
 *
 * A plugin checking the files of events:
 *
 * ```kotlin
 * header.checkJavaMultipleFiles(
 *     kind = "events",
 *     reason = "The Java class of an event must be a top-level class."
 * )
 * ```
 *
 * If the file does not set the option, the error says:
 * "The file matches the file patterns of events, but does not set the `java_multiple_files`
 * option to `true`. The Java class of an event must be a top-level class. Please add
 * `option java_multiple_files = true;` to the file."
 *
 * @param kind The kind of the checked files, in plural, as it appears in the error.
 *   For example, `"events"` gives "The file matches the file patterns of events".
 * @param reason The sentence telling why the Java classes must be top-level classes.
 * @see Compilation.error
 */
@Internal
public fun ProtoFileHeader.checkJavaMultipleFiles(kind: String, reason: String) {
    if (javaMultipleFiles()) {
        return
    }
    val option = optionList.find(JAVA_MULTIPLE_FILES)
    val span = option?.span?.takeIf { it.startLine > 0 }
    val fix = if (option != null) {
        "Please change the value of the `$JAVA_MULTIPLE_FILES` option to `true`."
    } else {
        "Please add `option $JAVA_MULTIPLE_FILES = true;` to the file."
    }
    Compilation.error(
        file = file,
        line = span?.startLine ?: 1,
        column = span?.startColumn ?: 1,
        message = "The file matches the file patterns of $kind, but does not set" +
                " the `$JAVA_MULTIPLE_FILES` option to `true`. $reason $fix"
    )
}
