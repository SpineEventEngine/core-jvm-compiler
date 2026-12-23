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

import io.spine.option.EveryIsOption
import io.spine.server.event.NoReaction
import io.spine.server.event.React
import io.spine.server.event.asA
import io.spine.server.event.asB
import io.spine.server.tuple.EitherOf2
import io.spine.tools.compiler.ast.event.FileEntered
import io.spine.tools.compiler.ast.find
import io.spine.tools.compiler.plugin.Reaction
import io.spine.tools.core.jvm.marker.event.EveryIsOptionDiscovered
import io.spine.tools.core.jvm.marker.event.everyIsOptionDiscovered

/**
 * Finds files with `(every_is)` option emitting [EveryIsOptionDiscovered], if found.
 */
internal class EveryIsOptionDiscovery : Reaction<FileEntered>() {

    @React
    override fun whenever(
        event: FileEntered
    ): EitherOf2<EveryIsOptionDiscovered, NoReaction> {
        val found = event.header.optionList.find<EveryIsOption>()
        return if (found != null) {
            everyIsOptionDiscovered {
                file = event.file
                option = found
                header = event.header
            }.asA()
        } else {
            noReaction().asB()
        }
    }
}
