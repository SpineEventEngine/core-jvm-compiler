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

package io.spine.tools.core.jvm.field

import com.intellij.psi.javadoc.PsiDocComment
import io.spine.tools.compiler.ast.Field
import io.spine.tools.compiler.ast.isList
import io.spine.tools.compiler.ast.isMap
import io.spine.tools.compiler.jvm.javaType
import io.spine.tools.compiler.type.TypeSystem
import io.spine.tools.psi.java.Environment.elementFactory
import org.intellij.lang.annotations.Language

/**
 * The Javadoc of a method that returns a strongly typed proto field.
 *
 * @see FieldAccessor
 */
internal class FieldAccessorDoc(
    private val field: Field,
    private val typeSystem: TypeSystem
) {

    private val fieldName: String = field.name.value

    /**
     * An optional prefix before the name of a field in Javadoc.
     *
     * Is empty if the field is neither a map, nor repeated.
     */
    private val kind: String = when {
        field.isList -> "{@code repeated} "
        field.isMap -> "{@code map} "
        else -> ""
    }

    private val element: String = when {
        field.isList -> "element"
        field.isMap -> "value"
        else -> "field"
    }

    private val fieldType: String by lazy {
        field.javaType(typeSystem)
    }

    fun javadoc(): PsiDocComment {
        @Language("JAVA") @Suppress("EmptyClass")
        val result = elementFactory.createDocCommentFromText("""
            /**
             * Returns the $kind{@code $fieldName} field.
             *
             * <p>The $element Java type is {@code $fieldType}. 
             */
            """.trimIndent()
        )
        return result
    }
}
