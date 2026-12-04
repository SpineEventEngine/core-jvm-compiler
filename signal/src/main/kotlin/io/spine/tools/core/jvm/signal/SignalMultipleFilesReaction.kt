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

import io.spine.server.event.Just
import io.spine.server.event.NoReaction
import io.spine.server.event.React
import io.spine.tools.compiler.ast.event.FileEntered
import io.spine.tools.compiler.plugin.Reaction
import io.spine.tools.compiler.settings.loadSettings
import io.spine.tools.core.jvm.checkJavaMultipleFiles
import io.spine.tools.core.jvm.settings.SignalSettings
import io.spine.tools.core.jvm.signal.rejection.checkRejectionConventions

/**
 * Reports a compilation error if a file of commands or events does not set
 * the `java_multiple_files` option to `true`.
 *
 * A file of commands or events is a file matching one of the file patterns of
 * [commands][SignalSettings.getCommands] or [events][SignalSettings.getEvents]
 * in the settings.
 *
 * Files of rejections follow the opposite rule: they must not set the option to `true`.
 * See [checkRejectionConventions].
 *
 * @see checkJavaMultipleFiles
 */
internal class SignalMultipleFilesReaction : Reaction<FileEntered>(), SignalPluginComponent {

    /**
     * The settings passed by the CoreJvm Compiler to [SignalPlugin].
     */
    private val settings: SignalSettings by lazy {
        loadSettings()
    }

    @React
    override fun whenever(event: FileEntered): Just<NoReaction> {
        val file = event.file
        when {
            settings.commands.match(file) -> event.header.checkJavaMultipleFiles(
                kind = "commands",
                reason = "The Java class of a command must be a top-level class."
            )
            settings.events.match(file) -> event.header.checkJavaMultipleFiles(
                kind = "events",
                reason = "The Java class of an event must be a top-level class."
            )
        }
        return Just.noReaction
    }
}
