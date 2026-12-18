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

import com.google.errorprone.annotations.OverridingMethodsMustInvokeSuper
import io.spine.base.EntityState
import io.spine.tools.compiler.ast.ProtoFileHeader
import io.spine.tools.compiler.context.findHeader
import io.spine.tools.core.annotation.ApiOption
import io.spine.tools.core.annotation.WithOptions
import io.spine.tools.core.annotation.file
import io.spine.tools.core.annotation.isTrue
import io.spine.tools.core.annotation.optionList

/**
 * Adds annotations to the types in the generated code.
 */
internal abstract class TypeAnnotator<T>(
    viewClass: Class<T>
): ProtoAnnotator<T>(viewClass) where T : EntityState<*>, T : WithOptions {

    /**
     * Annotates the type in accordance with the API level options of the given view.
     *
     * Options with the `false` value are skipped. Setting an API option to `false`
     * reverts the effect of the corresponding file-wide option, if any.
     */
    @OverridingMethodsMustInvokeSuper
    override fun annotate(view: T) {
        view.optionList
            .filter { it.value.isTrue() }
            .mapNotNull { ApiOption.findMatching(it) }
            .filter {
                val header = findHeader(view.file)!!
                needsAnnotation(it, header)
            }
            .map { annotationClass(it) }
            .forEach {
                annotateType(view, it)
            }
    }

    /**
     * Tells if the given message type, enum, or a service needs to be annotated
     * assuming the file header.
     *
     * If the file header tells having an outer Java class, options applied
     * at the file level and at type level may semantically duplicate each other.
     *
     * For example, if file options are `java_multiple_files = false` and `(internal_all) = true`,
     * there is no need to have `(internal_type) = true` on a message type.
     *
     * Implementations of this method should check such semantic duplications and
     * return `false` if found, and `true` otherwise.
     */
    protected abstract fun needsAnnotation(apiOption: ApiOption, header: ProtoFileHeader): Boolean

    /**
     * Adds the annotation to the type.
     */
    abstract fun annotateType(view: T, annotationClass: Class<out Annotation>)
}
