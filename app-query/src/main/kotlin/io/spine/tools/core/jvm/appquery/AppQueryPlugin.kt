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

import io.spine.tools.compiler.plugin.Plugin

/**
 * A Spine Compiler plugin responsible for code generation of Application Queries.
 *
 * An Application Query is declared by a top-level message which nests two messages
 * named `Query` and `Response`, in a file matching one of the file patterns of
 * the [settings][io.spine.tools.core.jvm.settings.AppQueries]. The file must set
 * the `java_multiple_files` option to `true`.
 *
 * The plugin applies the code generation actions of the settings to the `Query` messages.
 * By default, the `Query` class implements [AppQueryMessage][io.spine.base.AppQueryMessage]
 * parameterized with the class of the `Response`.
 *
 * @see QueryMultipleFilesReaction
 * @see AppQueryDiscovery
 * @see AppQueryRenderer
 * @see io.spine.tools.core.jvm.gradle.settings.AppQuerySettings
 */
public class AppQueryPlugin : Plugin(
    reactions = setOf(
        QueryMultipleFilesReaction(),
        AppQueryDiscovery()
    ),
    views = setOf(DiscoveredAppQueriesView::class.java),
    renderers = listOf(AppQueryRenderer())
) {
    public companion object {

        /**
         * The ID for obtaining settings of the plugin.
         */
        public val SETTINGS_ID: String = AppQueryPlugin::class.java.canonicalName

        /**
         * The name of the message nested in an Application Query to declare the request.
         */
        internal const val QUERY: String = "Query"

        /**
         * The name of the message nested in an Application Query to declare the result.
         */
        internal const val RESPONSE: String = "Response"
    }
}
