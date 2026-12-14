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

import io.spine.server.model.AbstractTypeKind
import io.spine.server.model.Receptors
import io.spine.server.model.UnfilteredReceptorKind
import io.spine.server.model.contractHandlerMismatch
import io.spine.server.model.contractNotMarked
import io.spine.server.model.defaultValues
import io.spine.server.model.duplicateReceptors
import io.spine.server.model.filteredReceptor
import io.spine.server.model.receptorAnnotationInAbstractType
import io.spine.server.model.severalReceptorAnnotations
import io.spine.server.model.typeParameters

/**
 * Calls the functions added to the server last among those that the check of receptors uses.
 *
 * The call fails with a [LinkageError] if the server in the classpath of KSP processors
 * is older than the functions. When the check starts using newer functions of the server,
 * this function should call them instead.
 *
 * The functions describing type parameters, default values, and broken contracts were
 * added after [severalReceptorAnnotations], all in the same version of the server.
 * They belong to a class that an older server has too, so the check of the classes
 * does not find them missing, and each of them is called. So does the function describing
 * a receptor of an abstract type, which was added after them. So do the functions
 * describing duplicate receptors and argument filters that receptors cannot have:
 * a later version of the server changed their parameters, so that the check can give
 * the arguments, and an older server has the functions with other parameters.
 *
 * The function is declared in its own file, so that [ReceptorPlacementProcessorProvider]
 * does not refer to the types of the server model.
 */
internal fun callLatestServerApi() {
    val probeMethod = "`probe()`"
    severalReceptorAnnotations(method = probeMethod, annotations = Receptors.all)
    typeParameters(listOf("T"))
    defaultValues(listOf("probe"))
    contractNotMarked(method = probeMethod, contract = probeMethod)
    contractHandlerMismatch(method = probeMethod, contract = probeMethod, annotation = probeMethod)
    receptorAnnotationInAbstractType(
        method = probeMethod,
        annotation = Receptors.all.first(),
        supertype = probeMethod,
        kind = AbstractTypeKind.INTERFACE
    )
    duplicateReceptors(
        cls = probeMethod,
        first = probeMethod,
        second = probeMethod,
        annotation = probeMethod
    )
    filteredReceptor(UnfilteredReceptorKind.COMMAND_ACCEPTING, probeMethod)
}
