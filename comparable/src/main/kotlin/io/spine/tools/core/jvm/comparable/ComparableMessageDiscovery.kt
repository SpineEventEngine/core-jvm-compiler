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

package io.spine.tools.core.jvm.comparable

import io.spine.option.CompareByOption
import io.spine.server.event.NoReaction
import io.spine.server.event.React
import io.spine.server.tuple.EitherOf2
import io.spine.server.tuple.EitherOf2.withA
import io.spine.server.tuple.EitherOf2.withB
import io.spine.tools.compiler.ast.event.TypeDiscovered
import io.spine.tools.compiler.ast.find
import io.spine.tools.compiler.plugin.Reaction
import io.spine.tools.compiler.settings.loadSettings
import io.spine.tools.core.jvm.comparable.event.ComparableMessageDiscovered
import io.spine.tools.core.jvm.comparable.event.comparableMessageDiscovered
import io.spine.tools.core.jvm.settings.Comparables

/**
 * Discovers comparable messages.
 */
internal class ComparableMessageDiscovery : Reaction<TypeDiscovered>(), ComparableComponent {

    private val settings: Comparables by lazy { loadSettings() }

    @React
    override fun whenever(
        event: TypeDiscovered
    ): EitherOf2<ComparableMessageDiscovered, NoReaction> {
        val options = event.type.optionList
        val compareBy = options.find<CompareByOption>()
        return compareBy?.let {
            withA(
                comparableMessageDiscovered {
                    type = event.type
                    option = compareBy
                    actions = settings.actions
                }
            )
        } ?: withB(noReaction())
    }
}
