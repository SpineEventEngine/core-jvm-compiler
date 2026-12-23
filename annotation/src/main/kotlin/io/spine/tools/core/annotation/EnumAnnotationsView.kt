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
import io.spine.tools.compiler.ast.event.EnumOptionDiscovered
import io.spine.tools.compiler.plugin.View
import io.spine.server.route.Route
import io.spine.tools.core.annotation.event.FileOptionMatched

/**
 * Gathers the API level options defined for an enum type.
 */
internal class EnumAnnotationsView : View<TypeName, EnumAnnotations, EnumAnnotations.Builder>() {

    @Subscribe
    fun on(e: FileOptionMatched) = alter {
        file = e.file
        // If the option is already present at the enum level, do not overwrite it.
        if (optionList.any { it.name == e.assumed.name }) {
            return@alter
        }
        addOption(e.assumed)
    }

    @Subscribe
    fun on(e: EnumOptionDiscovered) = alter {
        file = e.file
        // If the option was defined at the file level, overwrite it.
        optionBuilderList.find { it.name == e.option.name }?.let {
            it.value = e.option.value
            return@alter
        }
        addOption(e.option)
    }

    companion object {

        @Route
        fun route(e: FileOptionMatched) = e.toEnumTypeName()

        @Route
        fun route(e: EnumOptionDiscovered) = e.subject.name
    }
}
