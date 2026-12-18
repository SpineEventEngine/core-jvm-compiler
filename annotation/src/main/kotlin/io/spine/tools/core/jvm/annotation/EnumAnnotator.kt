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

import io.spine.tools.core.annotation.EnumAnnotations

/**
 * Annotates enum types with the given API level annotation.
 *
 * An `EnumAnnotator` takes the options gathered by
 * [EnumAnnotationsView][io.spine.tools.core.annotation.EnumAnnotationsView] and applies
 * them to the corresponding Java enum type as annotations from the `io.spine.annotation` package.
 *
 * @see io.spine.tools.core.annotation.EnumAnnotationsView
 */
internal class EnumAnnotator :
    MessageOrEnumAnnotator<EnumAnnotations>(EnumAnnotations::class.java) {

    override fun annotateType(view: EnumAnnotations, annotationClass: Class<out Annotation>) {
        val enumType = convention.declarationFor(view.type).name
        ApiAnnotation(enumType, annotationClass).let {
            it.registerWith(context)
            it.renderSources(sources)
        }
    }
}
