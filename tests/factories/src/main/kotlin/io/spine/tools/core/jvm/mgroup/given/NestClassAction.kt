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

import com.intellij.psi.PsiAnnotation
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

/**
 * A stub rendering action that adds a nested class called [`StudentId`][CLASS_NAME].
 */
class NestClassAction(type: MessageType, file: SourceFile<Java>, context: CodegenContext) :
    CreateNestedClass(type, file, CLASS_NAME, context) {

    override fun tuneClass() {
        cls.addLast(method)
    }

    private val javadoc: PsiDocComment by lazy {
        @Language("JAVA") @Suppress("EmptyClass")
        val doc = elementFactory.createDocCommentFromText("""
            /**
             * Returns the message class for test purposes.
             */           
            """.trimIndent()
        )
        doc
    }

    private val method: PsiMethod by lazy {
        val messageClassName = type.javaClassName(typeSystem)
        @Language("JAVA") @Suppress("EmptyClass")
        val newMethod = elementFactory.createMethodFromText("""
            public static Class messageClass() {
              return $messageClassName.class;    
            }                                
            """.trimIndent(), cls
        )
        newMethod.addFirst(javadoc)
        newMethod
    }

    @Language("JAVA") @Suppress("EmptyClass")
    override fun classJavadoc(): String = ""

    override fun createAnnotation(): PsiAnnotation? = null

    companion object {
        const val CLASS_NAME = "SomeNestedClass"
    }
}
