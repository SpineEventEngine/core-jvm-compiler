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

import com.google.protobuf.Empty
import io.spine.tools.compiler.ast.MessageType
import io.spine.tools.compiler.context.CodegenContext
import io.spine.tools.compiler.jvm.render.DirectMessageAction
import io.spine.tools.compiler.render.SourceFile
import io.spine.tools.code.Java
import io.spine.tools.core.jvm.GeneratedAnnotation
import io.spine.tools.core.jvm.OverrideAnnotation
import io.spine.tools.psi.addFirst
import io.spine.tools.psi.java.Environment.elementFactory
import io.spine.tools.psi.java.addLast
import org.intellij.lang.annotations.Language

/**
 * Adds `compareTo()` method to the message that qualifies as [Comparable].
 *
 * @param type The type of the message.
 * @param file The source code to which the action is applied.
 * @param context The code generation context in which this action runs.
 */
public class AddCompareTo(
    type: MessageType,
    file: SourceFile<Java>,
    context: CodegenContext
) : DirectMessageAction<Empty>(type, file, Empty.getDefaultInstance(), context) {

    @Language("JAVA")
    @Suppress("EmptyClass")
    override fun doRender() {
        val message = cls.name!!
        val method = elementFactory.createMethodFromText(
            """
            public int compareTo($message other) {
                return comparator.compare(this, other);                          
            }            
            """.trimIndent(), cls
        )
        method.run {
            addFirst(OverrideAnnotation.create())
            addFirst(GeneratedAnnotation.forPsi())
        }
        cls.addLast(method)
    }
}
