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

import io.spine.tools.compiler.jvm.annotation.TypeAnnotation
import io.spine.tools.compiler.render.SourceFile
import io.spine.tools.compiler.render.SourceFileSet
import io.spine.tools.compiler.render.forEachOfLanguage
import io.spine.tools.code.Java

/**
 * Annotates classes matching [name patterns specified][Settings.getInternalClassPatternList]
 * in [Settings] as [`internal`][Settings.AnnotationTypes.getInternal].
 *
 * The annotation type to be used is obtained from
 * the [`internal`][Settings.AnnotationTypes.getInternal] field of
 * the [Settings.AnnotationTypes] message.
 */
internal class ClassPatternAnnotator : PatternAnnotator() {

    override fun loadPatterns(): List<String> =
        settings.internalClassPatternList

    override fun render(sources: SourceFileSet) {
        sources.forEachOfLanguage<Java> { file ->
            val className = file.qualifiedTopClassName()
            if (matches(className)) {
                annotate(sources, file)
            }
        }
    }

    private fun annotate(sources: SourceFileSet, file: SourceFile<Java>) {
        TopClassAnnotation(annotationClass, file = file).let {
            it.registerWith(context)
            it.renderSources(sources)
        }
    }
}

private class TopClassAnnotation(annotation: Class<Annotation>, file: SourceFile<Java>) :
    TypeAnnotation<Annotation>(annotation, file = file) {
    override fun renderAnnotationArguments(file: SourceFile<Java>): String = ""
}
