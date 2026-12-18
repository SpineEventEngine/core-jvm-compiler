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

package io.spine.tools.core.jvm.marker

import io.spine.core.Subscribe
import io.spine.tools.compiler.plugin.View
import io.spine.tools.compiler.plugin.ViewRepository
import io.spine.server.route.EventRouting
import io.spine.tools.core.jvm.marker.event.IsOptionDiscovered
import io.spine.tools.kotlin.reference

/**
 * Matches a message type to the value of [(is)][io.spine.option.IsOption] option
 * declared in the type.
 */
internal class MessagesWithIsView : View<String, MessagesWithIs, MessagesWithIs.Builder>() {

    @Subscribe
    fun on(e: IsOptionDiscovered) = alter {
        addType(e.type)
    }

    internal class Repository : ViewRepository<String, MessagesWithIsView, MessagesWithIs>() {

        override fun setupEventRouting(routing: EventRouting<String>) {
            super.setupEventRouting(routing)
            routing.unicast<IsOptionDiscovered> { _, _ ->
                MessagesWithIsView::class.reference
            }
        }
    }
}
