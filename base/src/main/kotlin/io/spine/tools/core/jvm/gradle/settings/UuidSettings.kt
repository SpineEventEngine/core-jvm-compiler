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

package io.spine.tools.core.jvm.gradle.settings

import io.spine.annotation.VisibleForTesting
import io.spine.base.UuidValue
import io.spine.tools.compiler.jvm.render.ImplementInterface
import io.spine.tools.compiler.jvm.render.superInterface
import io.spine.tools.core.jvm.settings.ActionMap
import io.spine.tools.core.jvm.settings.Uuids
import io.spine.tools.core.jvm.settings.noParameter
import io.spine.tools.core.jvm.settings.uuids
import org.gradle.api.Project

/**
 * Settings for code generation for messages that qualify as [UuidValue].
 */
public class UuidSettings(project: Project) : SettingsWithActions<Uuids>(project, DEFAULT_ACTIONS) {

    override fun toProto(): Uuids {
        return uuids {
            this@uuids.actions = actions()
        }
    }

    public companion object {

        /**
         * The name of the default codegen action applied to [UuidValue]s.
         */
        @VisibleForTesting
        public val DEFAULT_ACTIONS: ActionMap = mapOf(
            ImplementInterface::class.java.name to
                    superInterface { name = UuidValue::class.java.name },

            "io.spine.tools.core.jvm.uuid.AddFactoryMethods" to noParameter
        )
    }
}
