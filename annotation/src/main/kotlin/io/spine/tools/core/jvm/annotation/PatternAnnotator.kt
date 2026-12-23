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

import io.spine.tools.compiler.render.SourceFile
import io.spine.tools.code.Java
import io.spine.tools.core.annotation.ApiOption
import java.io.File

/**
 * Abstract base for annotators that process the Java code basing on
 * the patterns passing via [Settings].
 */
internal abstract class PatternAnnotator : Annotator() {

    private val patterns: List<Regex> by lazy {
        loadPatterns().map {
            it.toRegex()
        }
    }

    /**
     * The type of the annotation to be used in the generated code.
     */
    protected val annotationClass: Class<Annotation> by lazy {
        annotationClass(ApiOption.INTERNAL)
    }

    /**
     * Loads the list of patterns to be used by this renderer.
     */
    abstract fun loadPatterns(): List<String>

    /**
     * Tells if the given code element matches one of the patterns given in settings.
     */
    protected fun matches(codeElement: String): Boolean =
        patterns.any { it.matches(codeElement) }
}

/**
 * Obtains the fully qualified name of the top-level class defined in this file.
 */
internal fun SourceFile<Java>.qualifiedTopClassName(): String =
    relativePath.toString().replace(File.separator, ".").replace(".java", "")
