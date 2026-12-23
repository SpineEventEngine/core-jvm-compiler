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

import io.spine.tools.compiler.ast.MessageType
import io.spine.tools.compiler.jvm.render.RenderActions
import io.spine.tools.compiler.jvm.render.TypeListRenderer
import io.spine.tools.compiler.render.SourceFile
import io.spine.tools.code.Java
import io.spine.tools.core.jvm.settings.Entities
import io.spine.tools.psi.java.execute

/**
 * Renders the code for the message types that qualify as [io.spine.base.EntityState].
 *
 * The renderer modifies the code if the [generateQueries][Entities.getGenerateQueries] flag is
 * set to `true` in the code generation settings.
 *
 * The actual code generation is performed by actions [defined][Entities.getActions] in
 * the code generation settings.
 */
public class EntityStateRenderer :
    TypeListRenderer<DiscoveredEntities, Entities>(),
    EntityPluginComponent {

    /**
     * Resolve the ambiguity of the property value in the multiple inheritance
     * from [TypeListRenderer] and [EntityPluginComponent].
     */
    override val consumerId: String
        get() = EntityPlugin.SETTINGS_ID

    override fun isEnabled(settings: Entities): Boolean = settings.generateQueries

    override fun doRender(type: MessageType, file: SourceFile<Java>) {
        execute {
            RenderActions(type, file, settings.actions, context).apply()
        }
    }
}
