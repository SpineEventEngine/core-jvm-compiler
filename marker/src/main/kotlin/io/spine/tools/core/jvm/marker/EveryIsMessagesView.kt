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
import io.spine.tools.compiler.ast.File
import io.spine.tools.compiler.ast.event.TypeDiscovered
import io.spine.tools.compiler.plugin.View
import io.spine.tools.core.jvm.marker.event.EveryIsOptionDiscovered

/**
 * Gathers messages declared in a file with `every_is` option.
 */
internal class EveryIsMessagesView : View<File, EveryIsMessages, EveryIsMessages.Builder>() {

    @Subscribe
    fun on(e: EveryIsOptionDiscovered) = alter {
        option = e.option
        header = e.header
    }

    @Subscribe
    fun on(e: TypeDiscovered) {
        val state = state()
        if (state.hasOption() && state.hasHeader()) {
            alter {
                addType(e.type)
            }
        }
    }
}
