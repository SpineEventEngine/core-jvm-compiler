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

package io.spine.tools.core.jvm.appquery

import io.spine.tools.code.Java
import io.spine.tools.compiler.ast.MessageType
import io.spine.tools.compiler.jvm.render.RenderActions
import io.spine.tools.compiler.jvm.render.TypeListRenderer
import io.spine.tools.compiler.render.SourceFile
import io.spine.tools.core.jvm.settings.AppQueries
import io.spine.tools.psi.java.execute

/**
 * Renders the code of the `Query` messages of Application Queries.
 *
 * The actual code generation is performed by the actions [defined][AppQueries.getActions]
 * in the code generation settings.
 */
internal class AppQueryRenderer :
    TypeListRenderer<DiscoveredAppQueries, AppQueries>(),
    AppQueryPluginComponent {

    /**
     * Resolves the ambiguity of the property value in the multiple inheritance
     * from [TypeListRenderer] and [AppQueryPluginComponent].
     */
    override val consumerId: String
        get() = AppQueryPlugin.SETTINGS_ID

    override fun isEnabled(settings: AppQueries): Boolean =
        settings.actions.actionMap.isNotEmpty()

    override fun doRender(type: MessageType, file: SourceFile<Java>) {
        execute {
            RenderActions(
                type = type,
                file = file,
                actions = settings.actions,
                context = context
            ).apply()
        }
    }
}
