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

import io.spine.annotation.VisibleForTesting
import io.spine.server.event.NoReaction
import io.spine.server.event.React
import io.spine.server.tuple.EitherOf4
import io.spine.tools.compiler.ast.File
import io.spine.tools.compiler.ast.MessageType
import io.spine.tools.compiler.ast.event.TypeDiscovered
import io.spine.tools.compiler.ast.matches
import io.spine.tools.compiler.plugin.Reaction
import io.spine.tools.compiler.settings.loadSettings
import io.spine.tools.core.jvm.settings.SignalSettings
import io.spine.tools.core.jvm.settings.Signals
import io.spine.tools.core.jvm.signal.event.CommandDiscovered
import io.spine.tools.core.jvm.signal.event.EventDiscovered
import io.spine.tools.core.jvm.signal.event.RejectionDiscovered
import io.spine.tools.core.jvm.signal.event.commandDiscovered
import io.spine.tools.core.jvm.signal.event.eventDiscovered
import io.spine.tools.core.jvm.signal.event.rejectionDiscovered

/**
 * Reacts to the [TypeDiscovered] event finding out if the discovered type is one
 * of the signals.
 *
 * Uses file patterns defined in [SignalSettings] to distinguish commands, events, or rejections.
 * [CommandDiscovered], [EventDiscovered], or [RejectionDiscovered] events are emitted accordingly.
 * If the discovered type is not a signal, the policy emits [NoReaction].
 *
 * @see CommandsPerFile
 * @see EventsPerFile
 * @see RejectionsPerFile
 */
internal class SignalDiscovery : Reaction<TypeDiscovered>(), SignalPluginComponent {

    private val settings: SignalSettings by lazy {
        loadSettings()
    }
    private val commands: Signals by lazy { settings.commands }
    private val events: Signals by lazy { settings.events }
    private val rejections: Signals by lazy { settings.rejections }

    @React
    override fun whenever(event: TypeDiscovered):
            EitherOf4<CommandDiscovered, EventDiscovered, RejectionDiscovered, NoReaction> {
        val msg = event.type
        if (msg.isNested) {
            // Signals are only top-level messages. Ignore nested types.
            return EitherOf4.withD(noReaction())
        }
        return if (commands.match(msg)) {
            EitherOf4.withA(commandDiscovered {
                file = event.file
                type = msg
            })
        } else if (events.match(msg)) {
            EitherOf4.withB(eventDiscovered {
                file = event.file
                type = msg
            })
        } else if (rejections.match(msg)) {
            EitherOf4.withC(rejectionDiscovered {
                file = event.file
                type = msg
            })
        } else {
            EitherOf4.withD(noReaction())
        }
    }
}

/**
 * Tells if the given message type matches one of the file patterns.
 */
@VisibleForTesting
internal fun Signals.match(type: MessageType): Boolean =
    patternList.any {
        it.matches(type)
    }

/**
 * Tells if the given file matches one of the file patterns.
 */
internal fun Signals.match(file: File): Boolean =
    patternList.any {
        it.matches(file)
    }

private val MessageType.isNested: Boolean
    get () = name.nestingTypeNameCount > 0
