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

import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSDeclaration
import com.google.devtools.ksp.symbol.KSPropertyAccessor
import com.google.devtools.ksp.symbol.KSValueArgument
import io.spine.server.model.DeprecatedResultError
import io.spine.server.model.DuplicateReceptorError
import io.spine.server.model.HandlerFieldFilterClashError
import io.spine.server.model.MisplacedReceptorAnnotationError
import io.spine.server.model.ReceptorRules

/**
 * The annotation classes that suppress compiler warnings and errors by their IDs.
 */
private val suppressions: List<Class<out Annotation>> = listOf(
    Suppress::class.java,
    SuppressWarnings::class.java
)

/**
 * The ID of the suppression used before CoreJvm renamed it
 * to [MisplacedReceptorAnnotationError.SUPPRESSION_ID].
 *
 * It is still honored, so that the code which suppresses the check with
 * the former ID stays suppressed. New code should use the current ID.
 */
private const val LEGACY_SUPPRESSION_ID = "MisplacedReceptor"

/**
 * The IDs of the suppression which turns off the check of misplaced receptors.
 */
private val suppressionIds: Set<String> = setOf(
    MisplacedReceptorAnnotationError.SUPPRESSION_ID,
    LEGACY_SUPPRESSION_ID
)

/**
 * Tells if reporting a misplaced receptor at this symbol is suppressed.
 *
 * The reporting is suppressed with `@Suppress` (Kotlin) or `@SuppressWarnings` (Java)
 * listing [MisplacedReceptorAnnotationError.SUPPRESSION_ID], placed at this symbol,
 * at a declaration enclosing it, or, in Kotlin, at its file.
 * The former ID, `"MisplacedReceptor"`, is still honored.
 */
internal fun KSAnnotated.isSuppressed(): Boolean = isSuppressed(suppressionIds)

/**
 * Tells if reporting a wrong signature of a receptor at this symbol is suppressed.
 *
 * The reporting is suppressed with `@Suppress` (Kotlin) or `@SuppressWarnings` (Java)
 * listing [ReceptorRules.SUPPRESSION_ID], placed at this symbol, at a declaration
 * enclosing it, or, in Kotlin, at its file. It covers the errors in the contract of
 * a receptor too.
 */
internal fun KSAnnotated.isSignatureSuppressed(): Boolean =
    isSuppressed(setOf(ReceptorRules.SUPPRESSION_ID))

/**
 * Tells if reporting a deprecated result of this receptor is suppressed.
 *
 * The reporting is suppressed with `@Suppress` (Kotlin) or `@SuppressWarnings` (Java)
 * listing [DeprecatedResultError.SUPPRESSION_ID], placed at the receptor itself.
 * Unlike other suppressions, it does not work at a declaration enclosing the receptor.
 */
internal fun KSAnnotated.isDeprecatedResultSuppressed(): Boolean =
    suppresses(setOf(DeprecatedResultError.SUPPRESSION_ID))

/**
 * Tells if reporting this receptor as a duplicate of another one is suppressed.
 *
 * The reporting is suppressed with `@Suppress` (Kotlin) or `@SuppressWarnings` (Java)
 * listing [DuplicateReceptorError.SUPPRESSION_ID], placed at this symbol, at a declaration
 * enclosing it, or, in Kotlin, at its file.
 */
internal fun KSAnnotated.isDuplicateSuppressed(): Boolean =
    isSuppressed(setOf(DuplicateReceptorError.SUPPRESSION_ID))

/**
 * Tells if reporting the filter of this receptor as clashing with the filter of another
 * receptor is suppressed.
 *
 * The reporting is suppressed with `@Suppress` (Kotlin) or `@SuppressWarnings` (Java)
 * listing [HandlerFieldFilterClashError.SUPPRESSION_ID], placed at this symbol,
 * at a declaration enclosing it, or, in Kotlin, at its file.
 */
internal fun KSAnnotated.isFilterClashSuppressed(): Boolean =
    isSuppressed(setOf(HandlerFieldFilterClashError.SUPPRESSION_ID))

/**
 * Tells if reporting at this symbol is suppressed with any of the given IDs, placed at
 * this symbol, at a declaration enclosing it, or at its file.
 */
private fun KSAnnotated.isSuppressed(ids: Set<String>): Boolean =
    generateSequence(this) { it.enclosing() }
        .any { it.suppresses(ids) }

/**
 * Obtains the declaration enclosing this one or, for a top-level declaration,
 * its file.
 *
 * A property accessor is enclosed by its property.
 */
private fun KSAnnotated.enclosing(): KSAnnotated? = when (this) {
    is KSPropertyAccessor -> receiver
    is KSDeclaration -> parentDeclaration ?: containingFile
    else -> null
}

/**
 * Tells if this symbol suppresses reporting with any of the given IDs.
 */
private fun KSAnnotated.suppresses(ids: Set<String>): Boolean =
    annotations
        .filter { annotation -> suppressions.any { annotation.isOf(it) } }
        .flatMap { it.arguments }
        .flatMap { it.values() }
        .any { it in ids }

/**
 * Obtains the values of this argument as a list.
 *
 * The value of an array argument comes as a list, while a single value
 * comes as is.
 */
private fun KSValueArgument.values(): List<Any?> =
    when (val argument = value) {
        is List<*> -> argument
        is Array<*> -> argument.toList()
        else -> listOf(argument)
    }
