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

package io.spine.tools.core.jvm.receptor

import com.google.devtools.ksp.symbol.KSPropertyAccessor
import io.spine.server.model.receptorAnnotationOnAccessor
import io.spine.string.Diags.backtick

/**
 * Describes the misuse of each receptor annotation of this accessor of a property.
 *
 * An accessor cannot be a receptor. This is the only problem reported, whatever
 * the annotation is, and however many of them there are. Telling that the annotation is
 * one of several, is not supported by the handler class, or is put on a static method would
 * suggest that the accessor could be a receptor without that problem.
 *
 * For the same reason, there is an error for each annotation: all of them are to be removed.
 *
 * The errors refer to the documentation of the annotation, and not to a runtime failure,
 * since the runtime does not see all such accessors.
 */
internal val KSPropertyAccessor.receptorErrors: List<String>
    get() = receptorAnnotations.map { annotation ->
        val problem = receptorAnnotationOnAccessor(
            property = receiver.reference,
            annotation = annotation,
            accessor = kind
        )
        "$problem See the documentation of ${backtick("@${annotation.simpleName}")} for details."
    }
