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

import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import io.spine.server.model.SignatureMismatchException
import io.spine.server.model.signatureMismatch
import io.spine.string.Diags.backtick

/**
 * The name of the exception that the runtime throws for a receptor with a wrong signature,
 * wrapped in backticks.
 */
private val signatureException: String =
    backtick(SignatureMismatchException::class.java.simpleName)

/**
 * Describes the given receptor whose signature breaks the rules of its annotation,
 * and the runtime failure it leads to.
 *
 * The [list of the issues][signatureMismatch] takes several lines, so the sentence about
 * the failure goes on a line of its own.
 *
 * @param function The receptor.
 * @param errors The texts of the errors in the signature.
 * @param warnings The texts of the warnings about the signature, which the runtime
 *   lists after the errors.
 */
internal fun BaseClass.signatureError(
    function: KSFunctionDeclaration,
    errors: List<String>,
    warnings: List<String>
): String {
    val problem = signatureMismatch(
        method = function.receptorReference,
        errors = errors,
        warnings = warnings
    )
    val failure = runtimeFailure(
        subject = function.noun.word,
        handlerClass = null,
        error = signatureException
    )
    return problem + System.lineSeparator() + failure
}

/**
 * Describes the given receptor whose signature has nothing but warnings.
 *
 * The runtime logs the same text and accepts the receptor, so the text mentions no failure.
 *
 * @param function The receptor.
 * @param warnings The texts of the warnings.
 */
internal fun signatureWarning(function: KSFunctionDeclaration, warnings: List<String>): String =
    signatureMismatch(
        method = function.receptorReference,
        errors = emptyList(),
        warnings = warnings
    )

/**
 * The reference to the method of this receptor, without backticks.
 *
 * A static method cannot be a receptor. So the method is the one of the declaring class,
 * even if the function of a companion object has a static method in the enclosing class.
 */
private val KSFunctionDeclaration.receptorReference: String
    get() = plainReference(owner = parentDeclaration as? KSClassDeclaration)
