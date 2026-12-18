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

import com.intellij.psi.PsiClass
import com.intellij.psi.PsiJavaFile
import com.intellij.psi.PsiMethod
import io.spine.tools.compiler.render.SourceFile
import io.spine.tools.compiler.render.SourceFileSet
import io.spine.tools.compiler.render.forEachOfLanguage
import io.spine.tools.code.Java
import io.spine.tools.java.isRepeatable
import io.spine.tools.java.reference
import io.spine.tools.psi.java.annotate
import io.spine.tools.psi.java.execute

/**
 * Annotates methods matching [name patterns specified][Settings.getInternalMethodNameList]
 * in [Settings] as [`internal`][Settings.AnnotationTypes.getInternal].
 *
 * The annotation type to be used is obtained from
 * the [`internal`][Settings.AnnotationTypes.getInternal] field of
 * the [Settings.AnnotationTypes] message.
 */
internal class MethodPatternAnnotator : PatternAnnotator() {

    override fun loadPatterns(): List<String> =
        settings.internalMethodNameList

    private val annotationCode: String by lazy {
        "@${annotationClass.reference}"
    }

    override fun render(sources: SourceFileSet) {
        sources.forEachOfLanguage<Java> {
            annotateIn(it)
        }
    }

    private fun annotateIn(file: SourceFile<Java>) {
        var updated = false
        val javaFile = file.psi() as PsiJavaFile
        execute {
            javaFile.classes.forEach {
                if (annotateInClass(it)) {
                    updated = true
                }
            }
        }
        if (updated) {
            val updatedCode = javaFile.text
            file.overwrite(updatedCode)
        }
    }

    private fun annotateInClass(cls: PsiClass): Boolean {
        var updated = false
        cls.methods.filter {
            matches(it.name)
        }.forEach {
            if (annotate(it)) {
                updated = true
            }
        }
        return updated
    }

    private fun annotate(method: PsiMethod): Boolean {
        val alreadyAnnotated = method.hasAnnotation(annotationClass.reference)
        if (alreadyAnnotated && !annotationClass.isRepeatable) {
            return false
        }
        method.annotate(annotationCode)
        return true
    }
}
