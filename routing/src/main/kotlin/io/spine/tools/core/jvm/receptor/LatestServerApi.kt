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
import io.spine.server.model.contractHandlerMismatch
import io.spine.server.model.contractNotMarked
import io.spine.server.model.defaultValues
import io.spine.server.model.duplicateCommandReceptors
import io.spine.server.model.duplicateEventReceptors
import io.spine.server.model.duplicateFilterValues
import io.spine.server.model.duplicateRejectionCommandReceptors
import io.spine.server.model.duplicateRejectionReceptors
import io.spine.server.model.duplicateStateSubscribers
import io.spine.server.model.filteredCommandReceptor
import io.spine.server.model.filteredStateSubscriber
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
 * describing duplicate receptors and argument filters that receptors cannot have,
 * which were added after it, all in the same version of the server.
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
    callReceptorScanApi()
}

/**
 * Calls the functions describing the problems that the [scan][ReceptorScan] of
 * the receptors of a class finds.
 */
private fun callReceptorScanApi() {
    val probe = "probe"
    val methods = listOf(probe, probe)
    duplicateCommandReceptors(cls = probe, annotation = probe, command = probe, methods = methods)
    duplicateEventReceptors(cls = probe, annotation = probe, event = probe, methods = methods)
    duplicateFilterValues(
        cls = probe,
        annotation = probe,
        event = probe,
        field = probe,
        methods = mapOf("first" to probe, "second" to probe)
    )
    duplicateStateSubscribers(cls = probe, state = probe, methods = methods)
    duplicateRejectionReceptors(
        cls = probe,
        annotation = probe,
        rejection = probe,
        methods = methods
    )
    duplicateRejectionCommandReceptors(
        cls = probe,
        annotation = probe,
        rejection = probe,
        command = probe,
        methods = methods
    )
    filteredCommandReceptor(
        cls = probe,
        annotation = probe,
        command = probe,
        method = probe,
        field = probe,
        value = probe
    )
    filteredStateSubscriber(
        cls = probe,
        state = probe,
        method = probe,
        field = probe,
        value = probe
    )
}
