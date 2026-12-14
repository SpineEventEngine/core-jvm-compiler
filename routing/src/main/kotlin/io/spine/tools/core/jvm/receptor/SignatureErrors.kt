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
import io.spine.server.model.ModelError
import io.spine.server.model.SignatureMismatchException
import io.spine.server.model.defaultValues
import io.spine.server.model.signatureMismatch
import io.spine.string.Diags.backtick
import java.lang.System.lineSeparator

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
 * @param method The reference to the method of the receptor, as the runtime gives it.
 * @param errors The texts of the errors in the signature.
 * @param warnings The texts of the warnings about the signature, which the runtime
 *   lists after the errors.
 */
internal fun BaseClass.signatureError(
    signature: JvmSignature,
    method: String,
    errors: List<String>,
    warnings: List<String>
): String {
    val problem = signatureMismatch(method, errors, warnings)
    val failure = runtimeFailure(
        subject = signature.function.noun.word,
        handlerClass = null,
        error = signatureException
    )
    return problem + lineSeparator() + failure
}

/**
 * Describes the given receptor whose signature has nothing but warnings.
 *
 * The runtime logs the same text and accepts the receptor, so the text mentions no failure.
 *
 * @param method The reference to the method of the receptor, as the runtime gives it.
 * @param warnings The texts of the warnings.
 */
internal fun signatureWarning(method: String, warnings: List<String>): String =
    signatureMismatch(
        method = method,
        errors = emptyList(),
        warnings = warnings
    )

/**
 * Describes the given function that declares parameters with default values,
 * while it gives its signature to the receptors that override it.
 *
 * Such a function is a contract method, or a receptor of a class whose model the runtime
 * does not build. The runtime calls the overriding receptors with all the arguments,
 * so the default values would never be used. The runtime does not check the function
 * itself, so the text mentions no failure.
 *
 * @param function The function with default values.
 * @param owner The class with the method of the function.
 * @param names The names of the parameters with default values, in the order of declaration.
 */
internal fun contractDefaultValuesError(
    function: KSFunctionDeclaration,
    owner: KSClassDeclaration,
    names: List<String>
): String =
    "The function ${function.reference(owner)} gives its signature to the receptors" +
            " that override it, which the runtime calls with all the arguments. " +
            defaultValues(names)

/**
 * Describes the given receptor that breaks the contract it fulfills, and the runtime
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
 * The name of the error that the runtime throws for a receptor that breaks its contract,
 * wrapped in backticks.
 */
private val modelError: String = backtick(ModelError::class.java.simpleName)
