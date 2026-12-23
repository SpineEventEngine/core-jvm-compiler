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

package io.spine.tools.core.jvm.comparable.action

import io.spine.tools.compiler.ast.MessageType
import io.spine.tools.compiler.context.CodegenContext
import io.spine.tools.compiler.jvm.render.ImplementInterface
import io.spine.tools.compiler.jvm.render.superInterface
import io.spine.tools.compiler.render.SourceFile
import io.spine.tools.code.Java

/**
 * Updates the code of the message that qualifies as [Comparable] by
 * making the type implement the [Comparable] interface.
 *
 * @param type The type of the message.
 * @param file The source code to which the action is applied.
 * @param context The code generation context in which this action runs.
 */
public class ImplementComparable(
    type: MessageType,
    file: SourceFile<Java>,
    context: CodegenContext
) : ImplementInterface(
    type,
    file,
    superInterface {
        name = Comparable::class.java.name
        genericArgument.add(type.name.simpleName)
    },
    context
)
