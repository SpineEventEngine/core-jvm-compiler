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

import io.spine.core.Subscribe
import io.spine.tools.compiler.ast.File
import io.spine.tools.compiler.plugin.View
import io.spine.tools.core.jvm.signal.event.CommandDiscovered
import io.spine.tools.core.jvm.signal.event.EventDiscovered
import io.spine.tools.core.jvm.signal.event.RejectionDiscovered

/**
 * Collects command types discovered in the Protobuf files passed to the Signal Plugin.
 *
 * @see [io.spine.base.CommandMessage]
 */
internal class CommandsPerFile : View<File, CommandActions, CommandActions.Builder>() {

    @Subscribe
    fun on(e: CommandDiscovered) = alter {
        addType(e.type)
    }
}

/**
 * Collects event types discovered in the Protobuf files passed to the Signal Plugin.
 *
 * @see [io.spine.base.EventMessage]
 */
internal class EventsPerFile : View<File, EventActions, EventActions.Builder>() {

    @Subscribe
    fun on(e: EventDiscovered) = alter {
        addType(e.type)
    }
}

/**
 * Collects rejection types discovered in the Protobuf files passed to the Signal Plugin.
 *
 * @see [io.spine.base.RejectionMessage]
 */
internal class RejectionsPerFile : View<File, RejectionActions, RejectionActions.Builder>() {

    @Subscribe
    fun on(e: RejectionDiscovered) = alter {
        addType(e.type)
    }
}
