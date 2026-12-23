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

package io.spine.tools.core.jvm.mgroup

import io.spine.server.event.NoReaction
import io.spine.server.event.React
import io.spine.server.event.asA
import io.spine.server.event.asB
import io.spine.server.tuple.EitherOf2
import io.spine.tools.compiler.ast.event.TypeDiscovered
import io.spine.tools.compiler.ast.isTopLevel
import io.spine.tools.compiler.plugin.Reaction
import io.spine.tools.compiler.settings.loadSettings
import io.spine.tools.core.jvm.mgroup.event.GroupedMessageDiscovered
import io.spine.tools.core.jvm.mgroup.event.groupedMessageDiscovered
import io.spine.tools.core.jvm.settings.GroupSettings
import io.spine.tools.core.jvm.settings.matches

/**
 * Detects message types matching [GroupSettings] in response to [TypeDiscovered] event.
 *
 * If the type matches one or more groups emits [GroupedMessageDiscovered] event.
 */
internal class GroupedMessageDiscovery : Reaction<TypeDiscovered>(), MessageGroupPluginComponent {

    private val settings: GroupSettings by lazy {
        loadSettings()
    }

    @React
    override fun whenever(
        event: TypeDiscovered
    ): EitherOf2<GroupedMessageDiscovered, NoReaction> {
        val type = event.type
        val matchingGroups = settings.groupList.filter {
            it.pattern.matches(type) && type.isTopLevel
        }
        return if (matchingGroups.isNotEmpty()) {
            groupedMessageDiscovered {
                this@groupedMessageDiscovered.type = type
                group.addAll(matchingGroups)
            }.asA()
        } else {
            noReaction().asB()
        }
    }
}
