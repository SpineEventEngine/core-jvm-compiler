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

import io.spine.server.model.ModelError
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
 * @param signature The signature of the receptor.
 * @param errors The texts of the errors in the signature.
 * @param warnings The texts of the warnings about the signature, which the runtime
 *   lists after the errors.
 */
internal fun BaseClass.signatureError(
    signature: JvmSignature,
    errors: List<String>,
    warnings: List<String>
): String {
    val problem = signatureMismatch(
        method = signature.reference,
        errors = errors,
        warnings = warnings
    )
    val failure = runtimeFailure(
        subject = signature.function.noun.word,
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
 * @param signature The signature of the receptor.
 * @param warnings The texts of the warnings.
 */
internal fun signatureWarning(signature: JvmSignature, warnings: List<String>): String =
    signatureMismatch(
        method = signature.reference,
        errors = emptyList(),
        warnings = warnings
    )

/**
 * The reference to the method with this signature, without backticks.
 */
private val JvmSignature.reference: String
    get() = function.plainReference(owner = owner, valueParameters = valueParameters)

/**
 * Describes the given receptor which breaks the contract it fulfills, and the runtime
 * failure it leads to.
 *
 * @param signature The signature of the receptor.
 * @param problem The text of the problem with the contract.
 */
internal fun BaseClass.contractError(signature: JvmSignature, problem: String): String {
    val failure = runtimeFailure(
        subject = signature.function.noun.word,
        handlerClass = null,
        error = modelError
    )
    return "$problem $failure"
}

/**
 * The name of the error that the runtime throws for a receptor which breaks its contract,
 * wrapped in backticks.
 */
private val modelError: String = backtick(ModelError::class.java.simpleName)
