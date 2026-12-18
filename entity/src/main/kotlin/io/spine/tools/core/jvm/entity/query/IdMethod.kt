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

package io.spine.tools.core.jvm.entity.query

import com.intellij.psi.PsiClass
import com.intellij.psi.javadoc.PsiDocComment
import io.spine.tools.compiler.jvm.ClassName
import io.spine.query.IdCriterion
import io.spine.tools.java.reference
import io.spine.tools.psi.addFirst
import io.spine.tools.psi.java.Environment.elementFactory
import io.spine.tools.psi.java.addLast
import org.intellij.lang.annotations.Language

/**
 * Generates the method for restricting query results to certain entity identifiers.
 *
 * @param queryBuilderClass
 *         the class in which to generate the method.
 * @param methodName
 *         the name of the method to generate.
 * @param idType
 *         the name of entity state identifier type.
 */
internal class IdMethod(
    private val entityStateClass: ClassName,
    private val queryBuilderClass: PsiClass,
    private val methodName: String,
    private val idType: String,
) {
    private val javadoc: PsiDocComment by lazy {
        val entityStateType = entityStateClass.simpleName
        @Language("JAVA") @Suppress("EmptyClass")
        val doc = elementFactory.createDocCommentFromText("""
            /**
             * Creates a criterion for the identifier of the {@link $entityStateType} entity state.
             */
            """.trimIndent()
        )
        doc
    }

    private val idCriterion: String = IdCriterion::class.java.reference

    @Language("JAVA") @Suppress("EmptyClass")
    private val returnType: String = "$idCriterion<$idType, ${queryBuilderClass.name}>"

    private val method by lazy {
        @Language("JAVA") @Suppress("EmptyClass", "NewClassNamingConvention")
        val newMethod = elementFactory.createMethodFromText("""
            public $returnType $methodName() {
                return new $idCriterion<>(this);
            }            
            """.trimIndent(), queryBuilderClass
        )
        newMethod.addFirst(javadoc)
        newMethod
    }

    /**
     * Adds the method to [queryBuilderClass].
     */
    fun render() {
        queryBuilderClass.addLast(method)
    }
}
