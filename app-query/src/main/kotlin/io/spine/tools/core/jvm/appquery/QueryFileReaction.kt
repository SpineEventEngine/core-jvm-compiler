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

import io.spine.server.event.Just
import io.spine.server.event.NoReaction
import io.spine.server.event.React
import io.spine.tools.compiler.Compilation
import io.spine.tools.compiler.ast.Option
import io.spine.tools.compiler.ast.event.FileEntered
import io.spine.tools.compiler.ast.matches
import io.spine.tools.compiler.jvm.JavaFileOptionNames.JAVA_MULTIPLE_FILES
import io.spine.tools.compiler.jvm.javaMultipleFiles
import io.spine.tools.compiler.plugin.Reaction
import io.spine.tools.compiler.settings.loadSettings
import io.spine.tools.core.jvm.settings.AppQueries

/**
 * Reports a compilation error if a file of Application Queries does not set
 * the `java_multiple_files` option to `true`.
 *
 * A file of Application Queries is a file matching one of the
 * [file patterns][AppQueries.getPatternList] in the settings.
 *
 * If the file sets the `java_multiple_files` option, the error refers to the option
 * and asks to change its value to `true`.
 * Otherwise, the option is `false` by default and there is no declaration to point at,
 * so the error refers to the beginning of the file and asks to add the option.
 */
internal class QueryFileReaction : Reaction<FileEntered>(), AppQueryPluginComponent {

    /**
     * The settings passed by the CoreJvm Compiler to [AppQueryPlugin].
     */
    private val settings: AppQueries by lazy {
        loadSettings()
    }

    @React
    override fun whenever(event: FileEntered): Just<NoReaction> {
        val file = event.file
        val isQueryFile = settings.patternList.any { it.matches(file) }
        if (isQueryFile && !event.header.javaMultipleFiles()) {
            val option = event.multipleFilesOption()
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
                message = "The file matches the file patterns of Application Queries," +
                        " but does not set the `$JAVA_MULTIPLE_FILES`" +
                        " option to `true`. The Java class of a message declaring" +
                        " an Application Query must be a top-level class. $fix"
            )
        }
        return Just.noReaction
    }
}

/**
 * Obtains the `java_multiple_files` option set in the file,
 * or `null` if the file does not set the option.
 */
private fun FileEntered.multipleFilesOption(): Option? =
    header.optionList.find { it.name == JAVA_MULTIPLE_FILES }
