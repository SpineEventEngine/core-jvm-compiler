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

package io.spine.tools.core.jvm

import com.intellij.psi.PsiAnnotation
import io.spine.annotation.Generated
import io.spine.tools.core.jvm.VersionHolder.version
import io.spine.tools.java.reference
import io.spine.tools.psi.java.Environment.elementFactory
import org.intellij.lang.annotations.Language

/**
 * Creates [PsiAnnotation] for marking code elements created by the CoreJvm Compiler.
 *
 * ## Implementation note
 * We do not cache the created instance of [PsiAnnotation] because PSI elements are mutable.
 * We would like to avoid unwanted propagation of a modification that could be made by
 * one renderer to others.
 *
 * @see Generated
 * @see forPsi
 * @see VersionHolder
 */
public object GeneratedAnnotation {

    public val defaultValue: String = "by Spine CoreJvm Compiler (version: ${version.value})"

    /**
     * Creates a new [PsiAnnotation] with the [Generated] annotation.
     *
     * @param value The string to be put into the annotation `value` parameter.
     *  The default value refers to the current version of Spine Model Compiler.
     */
    public fun forPsi(value: String = defaultValue): PsiAnnotation {
        val reference = Generated::class.java.reference
        @Language("JAVA") @Suppress("EmptyClass", "DuplicateStringLiteralInspection")
        val annotation = elementFactory.createAnnotationFromText(
            """
            @$reference("$value")
            """.trimIndent(), null
        )
        return annotation
    }
}
