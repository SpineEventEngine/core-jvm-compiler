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
import io.spine.tools.core.jvm.OverrideAnnotation.create
import io.spine.tools.java.reference
import io.spine.tools.psi.java.Environment.elementFactory

/**
 * Creates a [PsiAnnotation] for marking overridden methods.
 *
 * ## Implementation note
 * We do not cache the created instance of [PsiAnnotation] because PSI elements are mutable.
 * We want to avoid unwanted propagation of modifications made by one renderer to others.
 *
 * @see create
 */
public object OverrideAnnotation {

    /**
     * Creates a new [PsiAnnotation] with [Override].
     */
    public fun create(): PsiAnnotation {
        val reference = Override::class.java.reference
        val annotation = elementFactory.createAnnotationFromText("@$reference", null)
        return annotation
    }
}
