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
import io.spine.annotation.Internal
import io.spine.option.OptionsProto
import io.spine.query.EntityStateField
import io.spine.tools.core.jvm.settings.ActionMap
import io.spine.tools.core.jvm.settings.Entities
import io.spine.tools.core.jvm.settings.entities
import io.spine.tools.core.jvm.settings.noParameter
import io.spine.tools.proto.code.ProtoOption
import io.spine.tools.proto.code.protoOption
import org.gradle.api.Project
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty

/**
 * Configuration for entity state types' code generation.
 *
 * @param project The project for which settings are created.
 *
 * @see CoreJvmCompilerSettings.forEntities
 */
public class EntitySettings @VisibleForTesting public constructor(project: Project) :
    SettingsWithFields<Entities>(project, DEFAULT_ACTIONS) {

    /**
     * The Protobuf options that mark entity states.
     *
     * By default, the `(entity)` option is used.
     */
    @Internal
    public val options: SetProperty<String>

    private val generateQueries: Property<Boolean>

    init {
        markFieldsAs(EntityStateField::class.java.canonicalName)
        options = project.objects.setProperty(String::class.java)
        options.convention(
            setOf(OptionsProto.entity.descriptor.name)
        )
        generateQueries = project.objects.property(Boolean::class.java)
        generateQueries.convention(true)
    }

    /**
     * Enables type-safe query API generation for entity states.
     */
    public fun generateQueries() {
        generateQueries.set(true)
    }

    /**
     * Disables type-safe query API generation for entity states.
     */
    public fun skipQueries() {
        generateQueries.set(false)
    }

    override fun toProto(): Entities {
        return entities {
            option.addAll(options())
            generateQueries = this@EntitySettings.generateQueries.get()
            this@entities.actions = actions()
        }
    }

    private fun options(): List<ProtoOption> {
        return options.get().map { protoOption { name = it } }
    }

    public companion object {

        /**
         * The package common to all the default actions.
         */
        private const val PCKG = "io.spine.tools.core.jvm"

        /**
         * The name of the render action which makes the class of an entity state
         * implement [EntityState][io.spine.base.EntityState].
         *
         * The action is referenced by name because this module does not depend on
         * the `entity` module that declares it.
         */
        @VisibleForTesting
        internal const val IMPLEMENT_ENTITY_STATE: String = "$PCKG.entity.ImplementEntityState"

        /**
         * Names of render action classes applied by default to entity states.
         */
        @VisibleForTesting
        public val DEFAULT_ACTIONS: ActionMap = mapOf(
            "$PCKG.field.AddFieldClass" to noParameter,
            "$PCKG.entity.column.AddColumnClass" to noParameter,
            "$PCKG.entity.query.AddQuerySupport" to noParameter,
            IMPLEMENT_ENTITY_STATE to noParameter
        )
    }
}
