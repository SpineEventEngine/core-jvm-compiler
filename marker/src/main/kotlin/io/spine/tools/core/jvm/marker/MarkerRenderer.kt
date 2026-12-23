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

package io.spine.tools.core.jvm.marker

import io.spine.base.EntityState
import io.spine.tools.compiler.ast.MessageType
import io.spine.tools.compiler.jvm.render.BaseRenderer
import io.spine.tools.compiler.jvm.render.ImplementInterface
import io.spine.tools.compiler.jvm.render.SuperInterface
import org.checkerframework.checker.signature.qual.FullyQualifiedName

/**
 * The base interface for renderers that make a message type to implement an interface.
 */
internal abstract class MarkerRenderer<V : EntityState<*>> : BaseRenderer<V>() {

    /**
     * Makes the Java class corresponding to this message type implement the given [superInterface].
     */
    protected fun MessageType.implementInterface(superInterface: SuperInterface) {
        val file = sources.javaFileOf(this)
        val action = ImplementInterface(this, file, superInterface, context)
        action.render()
    }
}

/**
 * A fully qualified name of a Java interface.
 */
internal typealias InterfaceName = @FullyQualifiedName String
