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

package io.spine.tools.core.annotation

import io.spine.core.Subscribe
import io.spine.tools.compiler.ast.TypeName
import io.spine.tools.compiler.ast.event.FieldOptionDiscovered
import io.spine.tools.compiler.ast.event.MessageOptionDiscovered
import io.spine.tools.compiler.plugin.View
import io.spine.server.route.Route
import io.spine.tools.core.annotation.event.FileOptionMatched

/**
 * Gathers the options defined for a message type.
 *
 * Subscribes to [MessageOptionDiscovered] for obtaining directly set options.
 *
 * Subscribes to [FileOptionMatched] events for getting matches between file level options,
 * and type options that are assumed for all the types in the file.
 *
 * @see MessageAnnotationsView
 */
internal class MessageAnnotationsView :
    View<TypeName, MessageAnnotations, MessageAnnotations.Builder>() {

    @Subscribe
    fun on(e: MessageOptionDiscovered) = alter {
        file = e.file
        // If the option was defined at the file level, overwrite it.
        optionBuilderList.find { it.name == e.option.name }?.let {
            it.value = e.option.value
            return@alter
        }
        addOption(e.option)
    }

    @Subscribe
    fun on(e: FileOptionMatched) = alter {
        file = e.file
        // If the option is already present at the message level, do not overwrite it.
        if (optionList.any { it.name == e.assumed.name }) {
            return@alter
        }
        addOption(e.assumed)
    }

    companion object {

        @Route
        fun route(e: FileOptionMatched) = e.toMessageTypeName()

        @Route
        fun route(e: MessageOptionDiscovered) = e.subject.name

        @Route
        fun route(e: FieldOptionDiscovered) = e.subject.declaringType
    }
}
