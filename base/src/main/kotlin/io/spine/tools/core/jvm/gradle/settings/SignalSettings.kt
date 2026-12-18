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
import com.google.protobuf.stringValue
import io.spine.base.CommandMessage
import io.spine.base.EventMessage
import io.spine.base.EventMessageField
import io.spine.base.RejectionMessage
import io.spine.tools.compiler.ast.filePattern
import io.spine.tools.compiler.jvm.render.ImplementInterface
import io.spine.tools.compiler.jvm.render.superInterface
import io.spine.tools.core.jvm.field.AddFieldClass
import io.spine.tools.core.jvm.settings.ActionMap
import io.spine.tools.core.jvm.settings.Signals
import io.spine.tools.core.jvm.settings.signals
import io.spine.tools.java.reference
import org.gradle.api.Project

/**
 * Code generation settings for a type of signal messages.
 *
 * May configure all the events, all the rejections, or all the commands.
 * Settings applied to events do not automatically apply to rejections.
 *
 * @param project The project under which settings are created.
 * @param suffix The default file suffix to initialize the file filtering pattern in conventions.
 * @param defaultActions Code generation actions to be executed for this kind of signals.
 *
 * @constructor Creates a new instance under the given project.
 */
public class SignalSettings internal constructor(
    project: Project,
    suffix: String,
    defaultActions: ActionMap
) : GroupedByFilePatterns<Signals>(project, defaultActions) {

    init {
        val pattern = filePattern {
            this@filePattern.suffix = suffix
        }
        convention(pattern)
    }

    override fun toProto(): Signals {
        return signals {
            pattern.addAll(patterns())
            actions = actions()
        }
    }

    public companion object {

        private val FIELD_ACTION: ActionMap = mapOf(
            AddFieldClass::class.java.name to stringValue {
                value = EventMessageField::class.java.reference
            }
        )

        /**
         * Default codegen action for command messages.
         */
        @VisibleForTesting
        public val DEFAULT_COMMAND_ACTIONS: ActionMap = mapOf(
            ImplementInterface::class.java.name to superInterface {
                name = CommandMessage::class.java.reference
            }
        )

        /**
         * Default codegen action for event messages.
         */
        @VisibleForTesting
        public val DEFAULT_EVENT_ACTIONS: ActionMap = mapOf(
            ImplementInterface::class.java.name to superInterface {
                name = EventMessage::class.java.reference
            },
        ) + FIELD_ACTION

        /**
         * Default codegen action for rejection messages.
         */
        @VisibleForTesting
        public val DEFAULT_REJECTION_ACTIONS: ActionMap = mapOf(
            ImplementInterface::class.java.name to superInterface {
                name = RejectionMessage::class.java.reference
            }
        ) + FIELD_ACTION
    }
}
