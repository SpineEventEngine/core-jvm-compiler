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

package io.spine.tools.core.jvm.uuid

import io.spine.server.event.NoReaction
import io.spine.server.event.React
import io.spine.server.event.asA
import io.spine.server.event.asB
import io.spine.server.tuple.EitherOf2
import io.spine.tools.compiler.ast.MessageType
import io.spine.tools.compiler.ast.PrimitiveType
import io.spine.tools.compiler.ast.event.TypeDiscovered
import io.spine.tools.compiler.plugin.Reaction
import io.spine.tools.compiler.settings.loadSettings
import io.spine.tools.core.jvm.settings.Uuids
import io.spine.tools.core.jvm.uuid.event.UuidValueDiscovered
import io.spine.tools.core.jvm.uuid.event.uuidValueDiscovered

/**
 * Detects messages that qualify as [UuidValue][io.spine.base.UuidValue].
 */
internal class UuidValueDiscovery : Reaction<TypeDiscovered>(), UuidPluginComponent {

    private val settings: Uuids by lazy {
        loadSettings()
    }

    @React
    override fun whenever(
        event: TypeDiscovered
    ): EitherOf2<UuidValueDiscovered, NoReaction> {
        val type = event.type
        return if (type.isUuidValue()) {
            uuidValueDiscovered {
                this@uuidValueDiscovered.type = type
                settings = this@UuidValueDiscovery.settings
            }.asA()
        } else {
            noReaction().asB()
        }
    }
}

/**
 * Tells if this message type qualifies as [UuidValue][io.spine.base.UuidValue].
 */
private fun MessageType.isUuidValue(): Boolean {
    val oneField = fieldList.size == 1
    if (!oneField) {
        return false
    }
    val field = fieldList.first()
    val isString = field.type.primitive == PrimitiveType.TYPE_STRING
    val nameMatches = field.name.value == "uuid"
    return isString && nameMatches
}
