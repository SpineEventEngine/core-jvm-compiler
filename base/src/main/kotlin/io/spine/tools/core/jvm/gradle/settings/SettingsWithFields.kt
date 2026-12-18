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

import com.google.protobuf.Message
import io.spine.tools.core.jvm.field.AddFieldClass
import io.spine.tools.core.jvm.settings.ActionMap
import io.spine.tools.core.jvm.settings.BinaryClassName
import org.gradle.api.Project

/**
 * Code generation settings that include generation of
 * [field classes][io.spine.base.SubscribableField].
 *
 * Model Compiler generates the type-safe API for filtering messages by fields in queries
 * and subscriptions.
 *
 * @param S The Protobuf type reflecting a snapshot of these settings.
 *
 * @param project The project for which settings are created.
 * @param defaultActions Actions to be specified as the default value for the settings.
 */
public abstract class SettingsWithFields<S : Message> @JvmOverloads internal constructor(
    project: Project,
    defaultActions: ActionMap = mapOf()
) : SettingsWithActions<S>(project, defaultActions) {

    /**
     * Equips the field type with a superclass.
     *
     * @param className The canonical class name of an existing Java class.
     */
    public fun markFieldsAs(className: BinaryClassName) {
        useAction(AddFieldClass::class.java.name, className)
    }
}
