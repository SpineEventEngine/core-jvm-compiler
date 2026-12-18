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

package io.spine.tools.core.jvm.entity

import io.spine.core.Subscribe
import io.spine.tools.compiler.ast.File
import io.spine.tools.compiler.plugin.View
import io.spine.tools.core.jvm.entity.event.EntityStateDiscovered

/**
 * This view accumulates [EntityState][io.spine.base.EntityState] types discovered
 * in a file in response to the [EntityStateDiscovered] event.
 */
internal class DiscoveredEntitiesView :
    View<File, DiscoveredEntities, DiscoveredEntities.Builder>() {

    @Subscribe
    fun on(e: EntityStateDiscovered) = alter {
        addType(e.type)
    }
}
