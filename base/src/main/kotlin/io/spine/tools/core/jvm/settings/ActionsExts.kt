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

package io.spine.tools.core.jvm.settings

import com.google.protobuf.Any
import com.google.protobuf.Message
import io.spine.protobuf.pack
import io.spine.tools.compiler.render.Actions
import org.checkerframework.checker.signature.qual.FqBinaryName

/**
 * A fully qualified binary Java class name.
 */
public typealias BinaryClassName = @FqBinaryName String

/**
 * Maps qualified render action class names to parameters specified via Gradle settings.
 */
public typealias ActionMap = Map<BinaryClassName, Message>

/**
 * The shortcut for map entry value telling that an action has no parameter.
 *
 * @see Actions.getActionMap
 */
public val noParameter: Message = Any.getDefaultInstance()

/**
 * Transforms this action map into the map suitable when creating [Actions] by
 * packing values if they are not already instances of [Any].
 */
public fun ActionMap.pack(): Map<BinaryClassName, Any> {
    return map { (key, value) ->
        key to if (value is Any) value else value.pack()
    }.toMap()
}
