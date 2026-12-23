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

import io.spine.core.Subscribe
import io.spine.tools.compiler.ast.MessageType
import io.spine.tools.compiler.plugin.View
import io.spine.tools.core.jvm.mgroup.event.GroupedMessageDiscovered

/**
 * Gathers group settings for a matching message type.
 */
internal class GroupedMessageView : View<MessageType, GroupedMessage, GroupedMessage.Builder>() {

    @Subscribe
    fun on(e: GroupedMessageDiscovered) = alter {
        addAllGroup(e.groupList)
    }
}
