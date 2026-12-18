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

import io.spine.tools.compiler.jvm.ClassName
import io.spine.tools.compiler.jvm.annotation.TypeAnnotation
import io.spine.tools.compiler.render.SourceFile
import io.spine.tools.compiler.render.SourceFileSet
import io.spine.tools.code.Java

/**
 * Annotates a type with an annotation of the given class.
 */
internal class ApiAnnotation<T : Annotation>(
    subject: ClassName,
    annotationClass: Class<T>
) :
    TypeAnnotation<T>(annotationClass, subject) {

    override fun renderAnnotationArguments(file: SourceFile<Java>): String = ""

    /**
     * Opens access to [render] method inside this module.
     */
    fun doRender(sources: SourceFileSet) {
        render(sources)
    }
}
