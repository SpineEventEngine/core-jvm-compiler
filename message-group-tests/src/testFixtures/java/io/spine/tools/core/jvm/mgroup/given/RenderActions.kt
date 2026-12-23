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
import io.spine.tools.compiler.ast.MessageType
import io.spine.tools.compiler.context.CodegenContext
import io.spine.tools.compiler.jvm.render.CreateNestedClass
import io.spine.tools.compiler.render.SourceFile
import io.spine.tools.code.Java
import io.spine.tools.core.jvm.mgroup.given.StudentIdClass.Companion.CLASS_NAME
import org.intellij.lang.annotations.Language

/**
 * A stub renderer that adds a nested class called [`StudentId`][CLASS_NAME].
 */
class StudentIdClass(type: MessageType, file: SourceFile<Java>, context: CodegenContext) :
    CreateNestedClass(type, file, CLASS_NAME, context) {

    override fun tuneClass() {
        // Do nothing.
    }

    @Language("JAVA") @Suppress("EmptyClass")
    override fun classJavadoc(): String = "/** The class of student ID. */"

    override fun createAnnotation(): PsiAnnotation? = null

    companion object {
        const val CLASS_NAME = "StudentId"
    }
}
