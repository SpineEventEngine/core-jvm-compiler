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

import io.spine.tools.compiler.jvm.file.hasJavaRoot
import io.spine.tools.compiler.jvm.render.JavaRenderer
import io.spine.tools.compiler.jvm.render.RenderActions
import io.spine.tools.compiler.render.SourceFile
import io.spine.tools.compiler.render.SourceFileSet
import io.spine.tools.code.Java
import io.spine.tools.core.jvm.settings.GroupSettings
import io.spine.tools.psi.java.execute

/**
 * Renders code for message types gathered in [GroupedMessage].
 */
internal class GroupedMessageRenderer : JavaRenderer(), MessageGroupPluginComponent {

    /**
     * Resolve the ambiguity of the property value in the multiple inheritance
     * from [JavaRenderer] and [MessageGroupPluginComponent].
     */
    override val consumerId: String
        get() = MessageGroupPlugin.SETTINGS_ID

    private val settings: GroupSettings by lazy {
        loadSettings(GroupSettings::class.java)
    }

    private val enabledBySettings: Boolean
        get() = settings != GroupSettings.getDefaultInstance()

    override fun render(sources: SourceFileSet) {
        val relevant = sources.hasJavaRoot && enabledBySettings
        if (!relevant) {
            return
        }
        val types = findTypes()
        types.forEach {
            val sourceFile = sources.javaFileOf(it.type)
            execute {
                it.doRender(sourceFile)
            }
        }
    }

    private fun GroupedMessage.doRender(sourceFile: SourceFile<Java>) {
        groupList.forEach {
            RenderActions(type, sourceFile, it.actions, context).apply()
        }
    }

    private fun findTypes(): Set<GroupedMessage> {
        val found = select(GroupedMessage::class.java).all()
        return found
    }
}
