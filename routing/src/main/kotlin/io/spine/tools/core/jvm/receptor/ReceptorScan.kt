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

import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.symbol.FileLocation
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import io.spine.server.model.DuplicateReceptorError
import io.spine.server.model.HandlerFieldFilterClashError
import io.spine.server.model.ReceptorRules

/**
 * Reports the problems that the runtime finds when it collects the receptors of
 * a handler class, after their signatures are checked.
 *
 * The runtime scans the methods of a class once for each kind of receptor,
 * which [ReceptorRules] tells apart. A receptor that passes the check of
 * its signature is [added][add] here, and the problems are reported once
 * all such receptors of the round are added. The problems are:
 *
 *  1. **An argument filter on a receptor that cannot have one.** A receptor accepting
 *     a command, or a subscriber of an entity state, that is annotated with
 *     [Where][io.spine.core.Where]. The runtime rejects it with
 *     [ModelError][io.spine.server.model.ModelError] when it creates the receptor,
 *     so the receptor is reported at once, and no other problem is reported for it.
 *  2. **Duplicate receptors.** Receptors of the same kind in a class receive
 *     the same messages. The runtime rejects the class with [DuplicateReceptorError],
 *     which lists all such receptors. The scan reports them in one error, like
 *     the runtime, at the second of them in the code.
 *  3. **Clashing filters.** Two receptors of the same kind in a class filter the same
 *     message type by different fields. The runtime rejects the class with
 *     [HandlerFieldFilterClashError]. The scan reports a receptor whose filter clashes
 *     with that of a receptor before it in the code, together with the first such receptor.
 *
 * The runtime stops at the first of these problems, while the scan reports all of them.
 *
 * Two receptors receive the same messages if they take the same message type, and
 * filter them by the same value of the same field, or do not filter them. A receptor of
 * a rejection that takes the command that caused the rejection receives only
 * the rejections of this command. The runtime does not tell such receptors apart
 * by their filters. It still finds a clash of their filters, even if they take
 * the rejections of different commands.
 *
 * The runtime compares the values of the filters after it parses them according to
 * the type of the field, such as `1` and `+1` for an integer field. The scan cannot tell
 * the type of a field, and compares the values as they are written. So filters by
 * the same value written differently are left to the runtime.
 *
 * The runtime filters the subscribers of entity states by the type of the state
 * in [EntityStateChanged][io.spine.system.server.event.EntityStateChanged] events.
 * The scan compares them by the type of the state instead, so a subscriber of
 * `EntityStateChanged` events which clashes with them is left to the runtime too.
 * Receptors of a class that are checked in different rounds of the processing are
 * left to the runtime as well.
 *
 * A duplicate receptor is left out of the error if it, its class, a declaration
 * enclosing it, or its file is annotated with [DuplicateReceptorError.SUPPRESSION_ID].
 * The other receptors are still reported if two or more of them receive the same messages.
 * A pair of receptors with clashing filters is not reported if one of them, its class,
 * a declaration enclosing them, or their file is annotated with
 * [HandlerFieldFilterClashError.SUPPRESSION_ID]. Other pairs that these receptors make
 * are still reported if they are not suppressed. An argument filter that a receptor cannot
 * have is a problem of its signature, which [ReceptorRules.SUPPRESSION_ID] suppresses.
 * The runtime has no such suppressions, so they allow compiling such classes for tests only.
 *
 * @param logger The logger to report errors to.
 */
internal class ReceptorScan(private val logger: KSPLogger) {

    private val receptors = mutableListOf<ScannedReceptor>()

    /**
     * Adds the given receptor, whose signature the runtime accepts.
     *
     * Reports the receptor at once if it declares an argument filter that it cannot have.
     * Such a receptor is not added.
     */
    fun add(receptor: ScannedReceptor) {
        val filter = receptor.filter
        if (receptor.cannotFilter && filter != null) {
            logger.error(receptor.filteredError(filter), receptor.function)
        } else {
            receptors += receptor
        }
    }

    /**
     * Reports the duplicate receptors and the clashing filters among the added receptors.
     */
    fun report() {
        receptors.groupBy { it.ownerName to it.rules }
            .values
            .forEach { ofKind -> report(ofKind.sortedBy { it.line }) }
        receptors.clear()
    }

    /**
     * Reports the problems among the receptors of one kind in one class,
     * given in the order of the code.
     */
    private fun report(ofKind: List<ScannedReceptor>) {
        reportDuplicates(ofKind)
        reportClashes(ofKind)
    }

    /**
     * Reports each group of the given receptors that receive the same messages.
     *
     * The receptors at which the check is suppressed are left out of the groups.
     * A group is reported at its second receptor in the code, where the duplication starts.
     */
    private fun reportDuplicates(ofKind: List<ScannedReceptor>) {
        ofKind.filterNot { it.function.isDuplicateSuppressed() }
            .groupBy { it.key }
            .values
            .filter { it.size > 1 }
            .forEach { group -> logger.error(duplicateError(group), group[1].function) }
    }

    /**
     * Reports each of the given receptors whose filter clashes with that of a receptor
     * before it in the code, together with the first such receptor.
     */
    private fun reportClashes(ofKind: List<ScannedReceptor>) {
        ofKind.forEachIndexed { index, receptor ->
            val clashing = ofKind.subList(0, index).firstOrNull {
                it.clashesWith(receptor) && !suppressed(it, receptor) { isFilterClashSuppressed() }
            }
            if (clashing != null) {
                logger.error(clashError(clashing, receptor), receptor.function)
            }
        }
    }

    /**
     * Tells if reporting the problem of the given receptors is suppressed at one of them,
     * according to the given check.
     */
    private fun suppressed(
        first: ScannedReceptor,
        second: ScannedReceptor,
        isSuppressed: KSAnnotated.() -> Boolean
    ) = listOf(first, second).any { it.function.isSuppressed() }
}

/**
 * Tells if this receptor and the given one filter the same message type by different fields.
 *
 * Like the runtime, compares the filters as they are declared, even those that
 * the [key][ScannedReceptor.key] of a receptor ignores.
 */
private fun ScannedReceptor.clashesWith(other: ScannedReceptor): Boolean {
    val field = filter?.field
    val otherField = other.filter?.field
    return message == other.message && field != null && otherField != null && field != otherField
}

/**
 * The line of the function of this receptor in its file, or `0` if it is not known.
 */
private val ScannedReceptor.line: Int
    get() = (function.location as? FileLocation)?.lineNumber ?: 0

/**
 * The function of the receptor.
 */
private val ScannedReceptor.function: KSFunctionDeclaration
    get() = signature.function
