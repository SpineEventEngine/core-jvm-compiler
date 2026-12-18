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

import io.spine.option.IsOption
import io.spine.server.event.NoReaction
import io.spine.server.event.React
import io.spine.server.event.asA
import io.spine.server.event.asB
import io.spine.server.tuple.EitherOf2
import io.spine.tools.compiler.ast.event.TypeDiscovered
import io.spine.tools.compiler.ast.find
import io.spine.tools.compiler.plugin.Reaction
import io.spine.tools.core.jvm.marker.event.IsOptionDiscovered
import io.spine.tools.core.jvm.marker.event.isOptionDiscovered

/**
 * Finds message types with `(is)` option emitting [IsOptionDiscovered], if found.
 */
internal class IsOptionDiscovery : Reaction<TypeDiscovered>() {

    @React
    override fun whenever(
        event: TypeDiscovered
    ): EitherOf2<IsOptionDiscovered, NoReaction> {
        val found = event.type.optionList.find<IsOption>()
        return if (found != null) {
            isOptionDiscovered {
                file = event.file
                type = event.type
            }.asA()
        } else {
            noReaction().asB()
        }
    }
}
