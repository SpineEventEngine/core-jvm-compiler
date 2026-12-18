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
import io.spine.tools.compiler.ast.ServiceName
import io.spine.tools.compiler.ast.event.ServiceOptionDiscovered
import io.spine.tools.compiler.plugin.View
import io.spine.server.route.Route
import io.spine.tools.core.annotation.event.FileOptionMatched

/**
 * Gathers the options defined for a service.
 *
 * Subscribes to [ServiceOptionDiscovered] for obtaining directly set options.
 *
 * Subscribes to [FileOptionMatched] events for getting matches between file level options,
 * and type options that are assumed for all the types in the file.
 */
internal class ServiceAnnotationsView :
    View<ServiceName, ServiceAnnotations, ServiceAnnotations.Builder>() {

    @Subscribe
    fun on(e: ServiceOptionDiscovered) = alter {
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
        // If the option is already present at the service level, do not overwrite it.
        if (optionList.any { it.name == e.assumed.name }) {
            return@alter
        }
        addOption(e.assumed)
    }

    companion object {

        @Route
        fun route(e: FileOptionMatched) = e.toServiceName()

        @Route
        fun route(e: ServiceOptionDiscovered) = e.subject.name
    }
}
