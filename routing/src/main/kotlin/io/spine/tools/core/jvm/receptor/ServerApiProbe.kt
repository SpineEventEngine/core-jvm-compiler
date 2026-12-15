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
 * Probes the server in the classpath of KSP processors for the functions that
 * the check of receptors needs.
 *
 * The probe calls the functions with dummy arguments and ignores their results.
 * It fails with a [LinkageError] if the server is too old to have one of them.
 *
 * An older server may have all the classes that [ReceptorPlacementProcessorProvider]
 * looks up, but not a function added to one of them later. The lookup does not reveal
 * that, so the probe calls the functions that the lookup can miss. When the check starts
 * using another such function, add its call here.
 *
 * The function is declared in its own file, so that [ReceptorPlacementProcessorProvider]
 * does not refer to the types of the server model.
 */
internal fun probeServerApi() {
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
    probeReceptorScanApi()
}

/**
 * Probes the functions describing the problems that the [scan][ReceptorScan] of
 * the receptors of a class finds.
 */
private fun probeReceptorScanApi() {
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
