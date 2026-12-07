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
import io.spine.tools.compiler.ast.event.FileEntered
import io.spine.tools.compiler.ast.matches
import io.spine.tools.compiler.plugin.Reaction
import io.spine.tools.compiler.settings.loadSettings
import io.spine.tools.core.jvm.checkJavaMultipleFiles
import io.spine.tools.core.jvm.settings.AppQueries

/**
 * Reports a compilation error if a file of Application Queries does not set
 * the `java_multiple_files` option to `true`.
 *
 * A file of Application Queries is a file matching one of the
 * [file patterns][AppQueries.getPatternList] in the settings.
 *
 * @see checkJavaMultipleFiles
 */
internal class QueryMultipleFilesReaction : Reaction<FileEntered>(), AppQueryPluginComponent {

    /**
     * The settings passed by the CoreJvm Compiler to [AppQueryPlugin].
     */
    private val settings: AppQueries by lazy {
        loadSettings()
    }

    @React
    override fun whenever(event: FileEntered): Just<NoReaction> {
        if (settings.patternList.any { it.matches(event.file) }) {
            event.header.checkJavaMultipleFiles(
                kind = "Application Queries",
                reason = "The Java class of a message declaring an Application Query" +
                        " must be a top-level class."
            )
        }
        return Just.noReaction
    }
}
