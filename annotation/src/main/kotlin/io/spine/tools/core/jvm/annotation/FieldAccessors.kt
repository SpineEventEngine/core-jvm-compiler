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

package io.spine.tools.core.jvm.annotation

import com.intellij.psi.PsiMethod
import io.spine.string.Separator
import io.spine.string.camelCase
import io.spine.tools.compiler.ast.FieldName
import io.spine.tools.compiler.jvm.ClassName
import io.spine.tools.compiler.jvm.file.locate
import io.spine.tools.compiler.render.InsertionPoint
import io.spine.tools.compiler.render.TextCoordinates
import io.spine.tools.compiler.render.TextFactory.text
import io.spine.tools.psi.document

/**
 * An insertion point for the methods generated for a message field.
 *
 * The insertion point matches all the methods that contain a `CamelCase` version
 * of the field name in their name. As such it would match methods in a message class,
 * in a builder class, and in a `MessageOrBuilder` interface.
 */
internal class FieldAccessors(
    private val className: ClassName,
    private val field: FieldName
) : InsertionPoint {

    override val label: String
        get() = ""

    override fun locate(text: String): Set<TextCoordinates> = buildSet {
        val txt = text(text)
        val psiClass = txt.locate(className)
        check(psiClass != null) {
            "Unable to find the class `${className.canonical}` in the code below:" +
                    Separator.nl().repeat(2) + text
        }
        val camelCase = field.value.camelCase()
        psiClass.methods.forEach { method ->
            if (method.name.contains(camelCase)) {
                val lineNumber = method.modifierListStart()
                add(atLine(lineNumber))
            }
        }
        if (this.isEmpty()) {
            val qualifiedFieldName = className.canonical + "." + field.value
            val errorMsg = "Unable to find getter(s) for the field `$qualifiedFieldName`" +
                    " in the code below:" + Separator.nl().repeat(2) + text
            error(errorMsg)
        }
    }
}

/**
 * Returns the line number of the first non-Javadoc part of the method.
 */
private fun PsiMethod.modifierListStart(): Int {
    val offset = modifierList.textRange.startOffset
    val lineNumber = containingClass!!.document.getLineNumber(offset)
    return lineNumber
}
