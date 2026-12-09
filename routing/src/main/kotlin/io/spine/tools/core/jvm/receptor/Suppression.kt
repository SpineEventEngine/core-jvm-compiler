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
import com.google.devtools.ksp.symbol.KSValueArgument
import io.spine.server.model.MisplacedReceptorError

/**
 * The annotation classes that suppress compiler warnings and errors by their IDs.
 */
private val suppressions: List<Class<out Annotation>> = listOf(
    Suppress::class.java,
    SuppressWarnings::class.java
)

/**
 * Tells if reporting a misplaced receptor at this symbol is suppressed.
 *
 * The reporting is suppressed with `@Suppress` (Kotlin) or `@SuppressWarnings` (Java)
 * listing [MisplacedReceptorError.SUPPRESSION_ID], placed at this symbol, at a declaration
 * enclosing it, or, in Kotlin, at its file.
 */
internal fun KSAnnotated.isSuppressed(): Boolean =
    generateSequence(this) { it.enclosing() }
        .any { it.suppresses(MisplacedReceptorError.SUPPRESSION_ID) }

/**
 * Obtains the declaration enclosing this one or, for a top-level declaration,
 * its file.
 */
private fun KSAnnotated.enclosing(): KSAnnotated? =
    (this as? KSDeclaration)?.let { it.parentDeclaration ?: it.containingFile }

/**
 * Tells if this symbol suppresses reporting with the given ID.
 */
private fun KSAnnotated.suppresses(id: String): Boolean =
    annotations
        .filter { annotation -> suppressions.any { annotation.isOf(it) } }
        .flatMap { it.arguments }
        .any { id in it.values() }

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
