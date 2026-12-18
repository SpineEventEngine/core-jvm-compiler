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

package io.spine.tools.core.jvm.mgroup.given

import com.google.protobuf.Empty
import com.intellij.psi.PsiMethod
import com.intellij.psi.javadoc.PsiDocComment
import io.spine.tools.compiler.context.CodegenContext
import io.spine.tools.compiler.ast.MessageType
import io.spine.tools.compiler.render.SourceFile
import io.spine.tools.compiler.jvm.javaClassName
import io.spine.tools.code.Java
import io.spine.tools.compiler.jvm.render.CreateNestedClass
import io.spine.tools.psi.addFirst
import io.spine.tools.psi.java.addLast
import io.spine.tools.psi.java.Environment.elementFactory
import org.intellij.lang.annotations.Language
import io.spine.tools.compiler.jvm.render.DirectMessageAction
import io.spine.tools.java.reference
import io.spine.type.MessageType as MType

/**
 * A stub rendering action that adds a static method called `ownClass` that
 * obtains [io.spine.type.MessageType] instance that represents the generated message class.
 */
class AddOwnTypeMethod(
    type: MessageType,
    file: SourceFile<Java>,
    context: CodegenContext
) : DirectMessageAction<Empty>(type, file, Empty.getDefaultInstance(), context) {

    override fun doRender() {
        cls.addLast(method)
    }

    private val returnType: String = MType::class.java.reference

    private val javadoc: PsiDocComment by lazy {
        @Language("JAVA") @Suppress("EmptyClass")
        val doc = elementFactory.createDocCommentFromText("""
            /**
             * Returns an instance of {@link $returnType} describing this message class.
             */
            """.trimIndent()
        )
        doc
    }

    private val method: PsiMethod by lazy {
        @Language("JAVA") @Suppress("EmptyClass")
        val newMethod = elementFactory.createMethodFromText("""
            public static $returnType ownType() {
              return new $returnType(getDescriptor());    
            }                                
            """.trimIndent(), cls
        )
        newMethod.addFirst(javadoc)
        newMethod
    }
}
