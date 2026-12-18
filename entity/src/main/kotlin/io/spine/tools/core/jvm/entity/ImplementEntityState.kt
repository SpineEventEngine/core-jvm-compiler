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

import com.google.protobuf.Empty
import io.spine.base.AggregateState
import io.spine.base.EntityState
import io.spine.base.ProcessManagerState
import io.spine.base.ProjectionState
import io.spine.option.EntityOption
import io.spine.option.EntityOption.Kind.AGGREGATE
import io.spine.option.EntityOption.Kind.ENTITY
import io.spine.option.EntityOption.Kind.PROCESS_MANAGER
import io.spine.option.EntityOption.Kind.PROJECTION
import io.spine.option.EntityOption.Kind.VIEW
import io.spine.tools.compiler.ast.MessageType
import io.spine.tools.compiler.ast.firstField
import io.spine.tools.compiler.context.CodegenContext
import io.spine.tools.compiler.jvm.javaType
import io.spine.tools.compiler.jvm.render.DirectMessageAction
import io.spine.tools.compiler.jvm.render.ImplementInterface
import io.spine.tools.compiler.jvm.render.superInterface
import io.spine.tools.compiler.render.SourceFile
import io.spine.tools.code.Java
import io.spine.tools.compiler.ast.option
import io.spine.tools.compiler.ast.unpack
import io.spine.tools.java.reference
import kotlin.reflect.KClass

/**
 * Updates the Java code of a message type that qualifies as [EntityState] by
 * making it implement this interface, or an interface derived from [EntityState].
 *
 * The type of the selected interface is defined by the value of
 * the [kind][EntityOption.Kind] property of [EntityOption].
 *
 * ## API Note
 *
 * The class is public because its fully qualified name is used as a default
 * value in [EntitySettings][io.spine.tools.core.jvm.gradle.settings.EntitySettings].
 *
 * ## Implementation note
 *
 * The class descends from [DirectMessageAction] and delegates to [ImplementInterface] in
 * the [doRender] method instead of extending [ImplementInterface] directly.
 * This is so because of the following.
 * The resolution of the ID field type requires an instance of
 * [TypeSystem][io.spine.tools.compiler.type.TypeSystem].
 * The field type is passed as the generic parameter of the [EntityState] interface.
 * The [typeSystem] property is not yet initialized when the constructor is called.
 * Therefore, we have to use delegation rather than inheritance here.
 *
 * @param type The type of the message.
 * @param file The source code to which the action is applied.
 * @param context The code generation context in which this action runs.
 */
public class ImplementEntityState(
    type: MessageType,
    file: SourceFile<Java>,
    context: CodegenContext
) : DirectMessageAction<Empty>(type, file, Empty.getDefaultInstance(), context) {

    override fun doRender() {
        val idFieldType = type.firstField.javaType(typeSystem)
        val option = type.option<EntityOption>()
        val entityOption = option.unpack<EntityOption>()
        val iface = entityStateInterface(entityOption)
        val action = ImplementInterface(
            type,
            file,
            superInterface {
                name = iface.java.reference
                genericArgument.add(idFieldType)
            },
            context
        )
        action.render()
    }
}

private fun entityStateInterface(option: EntityOption): KClass<out EntityState<*>> {
    return when (option.kind) {
        AGGREGATE -> AggregateState::class
        PROCESS_MANAGER -> ProcessManagerState::class
        PROJECTION, VIEW -> ProjectionState::class
        ENTITY -> EntityState::class
        else -> error("Unsupported entity kind: `${option.kind}`.")
    }
}
