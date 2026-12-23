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
import com.intellij.psi.PsiMethod
import io.spine.tools.core.jvm.entity.EntityPlugin.Companion.THIS_REF_METHOD_NAME
import io.spine.tools.psi.java.Environment.elementFactory
import io.spine.tools.psi.java.addLast
import io.spine.tools.psi.java.annotateOverride
import org.intellij.lang.annotations.Language

/**
 * Generates [thisRef][io.spine.query.EntityQueryBuilder.thisRef] method for
 * the given [queryBuilder].
 */
internal class ThisRefMethod(private val queryBuilder: PsiClass) {

    private val method: PsiMethod by lazy {
        val thisRef = THIS_REF_METHOD_NAME
        @Language("JAVA")
        @Suppress("EmptyClass", "ProtectedMemberInFinalClass", "NewClassNamingConvention")
        val newMethod = elementFactory.createMethodFromText("""
            protected ${queryBuilder.name} $thisRef() {
                return this;            
            }            
            """.trimIndent(), queryBuilder
        )
        newMethod.annotateOverride()
        newMethod
    }

    /**
     * Adds the method to [queryBuilder].
     */
    fun render() {
        queryBuilder.addLast(method)
    }
}
