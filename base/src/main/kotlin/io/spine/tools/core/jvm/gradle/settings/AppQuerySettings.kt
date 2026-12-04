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

package io.spine.tools.core.jvm.gradle.settings

import io.spine.annotation.VisibleForTesting
import io.spine.base.MessageFile
import io.spine.tools.compiler.ast.filePattern
import io.spine.tools.core.jvm.settings.ActionMap
import io.spine.tools.core.jvm.settings.AppQueries
import io.spine.tools.core.jvm.settings.appQueries
import io.spine.tools.core.jvm.settings.noParameter
import org.gradle.api.Project

/**
 * Code generation settings for Application Queries.
 *
 * An Application Query is declared by a top-level message which nests two messages
 * named `Query` and `Response`, in a file matching one of the [patterns].
 * By default, the patterns select the files whose names end with `queries.proto`.
 * The patterns given via [includeFiles] replace the default one.
 * The files must set the `java_multiple_files` option to `true`.
 *
 * The code generation actions apply to the `Query` messages.
 * By default, the `Query` class implements
 * [AppQueryMessage][io.spine.base.AppQueryMessage] parameterized with its `Response` class.
 *
 * Setting [enabled] to `false` turns off both the code generation and the checks of
 * Application Queries.
 *
 * Example: selecting the files whose names end with `reports.proto` instead of
 * the default ones.
 *
 * ```kotlin
 * spine {
 *     coreJvm {
 *         compiler {
 *             forAppQueries {
 *                 includeFiles(by().suffix("reports.proto"))
 *             }
 *         }
 *     }
 * }
 * ```
 *
 * @param project The project under which settings are created.
 *
 * @see CoreJvmCompilerSettings.forAppQueries
 */
public class AppQuerySettings internal constructor(project: Project) :
    GroupedByFilePatterns<AppQueries>(project, DEFAULT_ACTIONS) {

    init {
        convention(filePattern { suffix = MessageFile.QUERIES.suffix() })
    }

    override fun toProto(): AppQueries {
        return appQueries {
            pattern.addAll(patterns())
            actions = actions()
        }
    }

    public companion object {

        /**
         * The name of the render action which makes the `Query` class implement
         * [AppQueryMessage][io.spine.base.AppQueryMessage].
         *
         * The action is referenced by name because this module does not depend on
         * the `app-query` module that declares it.
         */
        @VisibleForTesting
        internal const val IMPLEMENT_APP_QUERY: String =
            "io.spine.tools.core.jvm.appquery.ImplementAppQuery"

        /**
         * Names of render action classes applied by default to the `Query` messages.
         */
        @VisibleForTesting
        public val DEFAULT_ACTIONS: ActionMap = mapOf(
            IMPLEMENT_APP_QUERY to noParameter
        )
    }
}
