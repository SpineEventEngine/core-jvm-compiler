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

import io.spine.server.model.DuplicateReceptorError
import io.spine.server.model.HandlerFieldFilterClashError
import io.spine.server.model.ModelError
import io.spine.server.model.UnfilteredReceptorKind
import io.spine.server.model.duplicateReceptors
import io.spine.server.model.filterClash
import io.spine.server.model.filteredReceptor
import io.spine.string.Diags.backtick

/**
 * Describes this receptor, which declares an argument filter while receptors of
 * the given kind cannot have one, and the runtime failure it leads to.
 *
 * @param kind The kind of this receptor.
 */
internal fun ScannedReceptor.filteredError(kind: UnfilteredReceptorKind): String {
    val problem = filteredReceptor(kind, reference)
    val failure = base.runtimeFailure(
        subject = signature.function.noun.word,
        handlerClass = null,
        error = backtick(ModelError::class.java.simpleName)
    )
    return "$problem $failure"
}

/**
 * Describes the given receptors of one class, which receive the same messages,
 * and the runtime failure they lead to.
 *
 * @param first The receptor that comes first in the code.
 * @param second The receptor that comes later, at which the error is reported.
 */
internal fun duplicateError(first: ScannedReceptor, second: ScannedReceptor): String {
    val problem = duplicateReceptors(
        cls = second.ownerName,
        first = first.reference,
        second = second.reference,
        annotation = second.annotation.simpleName
    )
    return "$problem ${second.classFailure(DuplicateReceptorError::class.java)}"
}

/**
 * Describes the given receptors of one class, which filter the same message type
 * by different fields, and the runtime failure they lead to.
 *
 * @param first The receptor that comes first in the code.
 * @param second The receptor that comes later, at which the error is reported.
 */
internal fun clashError(first: ScannedReceptor, second: ScannedReceptor): String {
    val problem = filterClash(
        cls = second.ownerName,
        first = first.reference,
        second = second.reference
    )
    return "$problem ${second.classFailure(HandlerFieldFilterClashError::class.java)}"
}

/**
 * Says that the class with this receptor would fail at runtime with the given error.
 */
private fun ScannedReceptor.classFailure(error: Class<out ModelError>): String =
    base.runtimeFailure(
        subject = signature.function.noun.word,
        handlerClass = signature.owner,
        error = backtick(error.simpleName)
    )
