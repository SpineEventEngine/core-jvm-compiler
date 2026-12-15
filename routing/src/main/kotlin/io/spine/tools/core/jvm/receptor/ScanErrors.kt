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
import io.spine.server.model.duplicateCommandReceptors
import io.spine.server.model.duplicateEventReceptors
import io.spine.server.model.duplicateFilterValues
import io.spine.server.model.duplicateRejectionCommandReceptors
import io.spine.server.model.duplicateRejectionReceptors
import io.spine.server.model.duplicateStateSubscribers
import io.spine.server.model.filterClash
import io.spine.server.model.filteredCommandReceptor
import io.spine.server.model.filteredStateSubscriber
import io.spine.string.Diags.backtick

/**
 * Describes this receptor, which declares the given argument filter while it
 * [cannot have one][ScannedReceptor.cannotFilter], and the runtime failure it leads to.
 */
internal fun ScannedReceptor.filteredError(filter: ArgumentFilter): String {
    val problem = if (takesCommand) {
        filteredCommandReceptor(
            cls = ownerName,
            annotation = annotation.simpleName,
            command = messageName,
            method = shortReference,
            field = filter.field,
            value = filter.value
        )
    } else {
        filteredStateSubscriber(
            cls = ownerName,
            state = messageName,
            method = shortReference,
            field = filter.field,
            value = filter.value
        )
    }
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
 * Like the runtime, lists the receptors in the alphabetical order of their references, and
 * tells commands, entity states, and rejections from other events. For a rejection,
 * it also tells whether the receptors take the rejected command. For an event,
 * it tells whether the receptors filter it.
 *
 * @param receptors The receptors with the same [key][ScannedReceptor.key], at least two.
 */
internal fun duplicateError(receptors: List<ScannedReceptor>): String {
    val sorted = receptors.sortedBy { it.shortReference }
    val first = sorted.first()
    val cls = first.ownerName
    val annotation = first.annotation.simpleName
    val message = first.messageName
    val methods = sorted.map { it.shortReference }
    val origin = first.originName
    val filter = first.key.filter
    val problem = when {
        first.takesCommand -> duplicateCommandReceptors(
            cls = cls, annotation = annotation, command = message, methods = methods
        )
        sorted.any { it.takesState } -> duplicateStateSubscribers(
            cls = cls, state = message, methods = methods
        )
        origin != null -> duplicateRejectionCommandReceptors(
            cls = cls,
            annotation = annotation,
            rejection = message,
            command = origin,
            methods = methods
        )
        filter != null -> duplicateFilterValues(
            cls = cls,
            annotation = annotation,
            event = message,
            field = filter.field,
            methods = sorted.associate { it.shortReference to filter.value }
        )
        first.takesRejection -> duplicateRejectionReceptors(
            cls = cls, annotation = annotation, rejection = message, methods = methods
        )
        else -> duplicateEventReceptors(
            cls = cls, annotation = annotation, event = message, methods = methods
        )
    }
    return "$problem ${first.classFailure(DuplicateReceptorError::class.java)}"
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
