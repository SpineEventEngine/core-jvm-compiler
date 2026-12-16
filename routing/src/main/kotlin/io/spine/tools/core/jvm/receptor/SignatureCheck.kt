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
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.Modifier
import io.spine.core.ContractFor
import io.spine.server.model.AccessModifier
import io.spine.server.model.ReceptorRules
import io.spine.server.model.SignatureMismatchException
import io.spine.server.model.accessModifierMismatch
import io.spine.server.model.contractHandlerMismatch
import io.spine.server.model.contractNotMarked
import io.spine.server.model.defaultValues
import io.spine.server.model.parametersMismatch
import io.spine.server.model.prohibitedException
import io.spine.server.model.returnTypeMismatch
import io.spine.server.model.typeParameters

/**
 * Reports the receptors whose signatures break the [rules][ReceptorRules] of
 * their annotations.
 *
 * The check applies the same rules as the runtime and uses the same texts:
 *
 *  1. A receptor may not declare type parameters, or parameters with default values.
 *     The type of the result, the types of the parameters, and the exceptions a receptor
 *     declares must match the rules.
 *     Otherwise, the runtime rejects the class with [SignatureMismatchException], so
 *     the problems are reported as one error, in the order the runtime lists them.
 *  2. The access modifier should be one of the recommended ones. Otherwise, the runtime
 *     logs a warning, so the problem is reported as a warning. If the receptor has errors
 *     too, the warning is listed after them, as the runtime does.
 *  3. A `protected` receptor that fulfills a contract of a superclass must match it:
 *     the contract method must be marked with [ContractFor], and require the annotation
 *     of the receptor. Otherwise, the runtime throws
 *     [ModelError][io.spine.server.model.ModelError] while it tests the access modifier,
 *     so the problem is reported alone, whatever other problems the signature has.
 *
 * Only the receptors of concrete classes are checked. The runtime rejects a receptor of
 * an abstract class or an interface whatever its signature, and the placement check
 * reports it instead.
 *
 * The runtime requires the entity state taken by a subscriber to implement
 * [EntityState][io.spine.base.EntityState] and to be declared with the `(entity)` option.
 * The check requires only the interface, and leaves the option to the runtime. The option
 * is kept only in the descriptor of the message, which a symbol processor cannot read.
 * By default, the CoreJvm Compiler makes only the messages with the option implement
 * the interface. The settings of the compiler may name other options for entity states.
 * The code generated for such a state is the same, so it cannot tell the two apart.
 *
 * Two rules are stricter than the runtime:
 *
 *  1. A receptor may not take or return a Kotlin value class, even one that wraps a signal
 *     and so is compiled to the type of the signal. The value class would hide the contract
 *     of the receptor. See [ValueClasses]. Such a receptor is reported before the rules of
 *     the runtime are checked.
 *  2. A method marked with [ContractFor] may not declare parameters with default values.
 *     The runtime does not check such a method, but it gives its signature to the receptors
 *     that override it. The runtime calls them with all the arguments, so the default values
 *     would never be used. See [checkDefaultValues].
 *
 * The check is not run for a receptor whose reporting is
 * [suppressed][isSignatureSuppressed] with
 * [ReceptorRules.SUPPRESSION_ID][io.spine.server.model.ReceptorRules.SUPPRESSION_ID]
 * at the function, at the class with its method, at a declaration enclosing them,
 * or at their file.
 *
 * A receptor whose signature the runtime accepts, with or without warnings, is added
 * to the given [scan][ReceptorScan] of the receptors of its class.
 *
 * @param resolver The resolver of the current round.
 * @param logger The logger to report errors and warnings to.
 * @param scan The scan to add the accepted receptors to.
 */
internal class SignatureCheck(
    private val resolver: Resolver,
    private val logger: KSPLogger,
    private val scan: ReceptorScan
) {
    private val types = JvmTypes(resolver)
    private val matcher = RuleMatcher(types)
    private val names = JavaNames(resolver, types)

    /**
     * Checks the signature of the given function of the [owner] class, which derives from
     * the [base] class.
     *
     * A receptor of an abstract class, or one whose reporting is suppressed,
     * is not checked.
     *
     * @param function The function, which has no problem of the placement.
     * @param owner The class with the method of the function.
     * @param base The base class of the owner.
     * @param annotation The receptor annotation of the function.
     */
    fun check(
        function: KSFunctionDeclaration,
        owner: KSClassDeclaration,
        base: BaseClass,
        annotation: Class<out Annotation>
    ): Progress {
        if (!owner.isConcrete || function.isSignatureSuppressed()) {
            return Progress.DONE
        }
        val signature = JvmSignature(function, owner, resolver, types)
        return if (signature.isResolved) {
            report(base, signature, annotation)
            Progress.DONE
        } else {
            Progress.DEFERRED
        }
    }

    /**
     * Reports the parameters with default values that the given contract method declares.
     *
     * The runtime does not check such a function, but it gives its signature to
     * the receptors that override it.
     *
     * A contract method that is also a receptor is skipped. In a concrete class, it is
     * checked together with the rest of its signature. In an abstract class, it is
     * a misplaced receptor. So is a function whose reporting is suppressed.
     *
     * @param function The function marked with [ContractFor].
     */
    fun checkDefaultValues(function: KSFunctionDeclaration) {
        val owner = function.parentDeclaration as? KSClassDeclaration ?: return
        val names = function.defaultValueNames()
        val receptor = function.receptorAnnotations.isNotEmpty()
        if (names.isNotEmpty() && !receptor && !function.isSignatureSuppressed()) {
            logger.error(contractDefaultValuesError(function, owner, names), function)
        }
    }

    /**
     * Reports the problems with the given signature, if any.
     *
     * Value classes are reported first, and alone. Then a broken contract is reported
     * alone, as the runtime does. Otherwise, the problems with the rules are reported.
     * A receptor with no errors is added to the [scan].
     */
    private fun report(
        base: BaseClass,
        signature: JvmSignature,
        annotation: Class<out Annotation>
    ) {
        val function = signature.function
        val valueClasses = ValueClasses(function)
        if (valueClasses.found) {
            logger.error(valueClasses.error(function.reference(signature.owner)), function)
            return
        }
        val contractProblem = contractProblem(signature, annotation)
        if (contractProblem != null) {
            logger.error(base.contractError(signature, contractProblem), function)
            return
        }
        val rules = ReceptorRules.of(annotation.kotlin, matcher.firstIsCommand(signature))
        val name = annotation.simpleName
        // The order is the one in which the runtime lists the problems.
        val errors = listOfNotNull(
            signature.typeParametersError(),
            signature.defaultValuesError(),
            returnTypeMismatch(name).takeUnless { matcher.allowsResult(rules, signature) },
            parametersMismatch(name).takeUnless { matcher.allowsParameters(rules, signature) },
            rules.prohibitedExceptionOf(signature)
        )
        val warnings = listOfNotNull(signature.modifierMismatch(name))
        val method = names.reference(signature)
        if (errors.isNotEmpty()) {
            val message = base.signatureError(signature, method, errors, warnings)
            logger.error(message, signature.function)
        } else {
            if (warnings.isNotEmpty()) {
                logger.warn(signatureWarning(method, warnings), signature.function)
            }
            val receptor = ScannedReceptor(
                signature = signature,
                rules = rules,
                annotation = annotation,
                base = base,
                reference = method,
                matcher = matcher
            )
            scan.add(receptor)
        }
    }

    /**
     * Describes the problem with the contract that the given signature fulfills,
     * or returns `null` if there is none.
     *
     * The runtime looks for the contract only for a `protected` method, while it tests
     * the access modifier. If the contract method is not marked with [ContractFor], or
     * requires another receptor annotation, the runtime throws
     * [ModelError][io.spine.server.model.ModelError] at once, whatever other problems
     * the signature has.
     *
     * @param signature The signature of the receptor.
     * @param annotation The receptor annotation, which the contract must require.
     */
    private fun contractProblem(
        signature: JvmSignature,
        annotation: Class<out Annotation>
    ): String? {
        val contract = signature.contract
            ?.takeIf { signature.modifier == AccessModifier.PROTECTED_CONTRACT }
            ?: return null
        val marker = contract.function.annotations.firstOrNull { it.isOf(ContractFor::class.java) }
        val handler = marker?.arguments
            ?.firstOrNull { it.name?.asString() == handlerParameter }
            ?.value as? KSType
        val method = names.reference(signature)
        val contractText = names.reference(contract)
        return when {
            marker == null -> contractNotMarked(method = method, contract = contractText)
            handler == null || handler.className == annotation.canonicalName -> null
            else -> contractHandlerMismatch(
                method = method,
                contract = contractText,
                annotation = handler.declaration.simpleName.asString()
            )
        }
    }

    /**
     * Describes the type parameters that the function of this signature declares,
     * or returns `null` if there are none.
     *
     * The type parameters of the class with the method do not count.
     */
    private fun JvmSignature.typeParametersError(): String? =
        function.typeParameters
            .map { it.name.asString() }
            .takeIf { it.isNotEmpty() }
            ?.let(::typeParameters)

    /**
     * Describes the parameters with default values that the function of this signature
     * declares, or returns `null` if there are none.
     *
     * The default values that an override inherits are reported only for the function
     * that declares them. See [defaultValueNames].
     *
     * For a function annotated with [JvmOverloads], the Kotlin compiler generates overloads
     * that drop such parameters and keep the receptor annotation. The runtime reports
     * the same error for each of them, while the function is reported once here.
     */
    private fun JvmSignature.defaultValuesError(): String? =
        function.defaultValueNames()
            .takeIf { it.isNotEmpty() }
            ?.let(::defaultValues)

    /**
     * Obtains the names of the parameters with default values that this function declares,
     * in the order of declaration.
     *
     * An override has none: Kotlin does not let it declare default values, and
     * the runtime accepts its method, which takes all the arguments. The default values
     * that it inherits are reported for the function that declares them, whether it is
     * a receptor of a concrete class or a contract method.
     */
    private fun KSFunctionDeclaration.defaultValueNames(): List<String> =
        parameters
            .takeUnless { Modifier.OVERRIDE in modifiers }
            .orEmpty()
            .filter { it.hasDefault }
            .map { it.name?.asString().orEmpty() }

    /**
     * Describes the exceptions of the given signature that these rules prohibit,
     * or returns `null` if there are none.
     */
    private fun ReceptorRules.prohibitedExceptionOf(signature: JvmSignature): String? {
        val allowed = allowedThrowable
        val prohibited = signature.exceptions
            .filterNot { allowed != null && types.isSubtype(it, allowed) }
            .map(names::className)
        return when {
            prohibited.isEmpty() -> null
            allowed == null -> prohibitedException(prohibited)
            else -> prohibitedException(prohibited, allowed.java.canonicalName)
        }
    }

    /**
     * Describes the access modifier of this signature if it is not among the recommended
     * ones, or returns `null` if it is.
     *
     * @param annotation The simple name of the receptor annotation.
     */
    private fun JvmSignature.modifierMismatch(annotation: String): String? {
        val actual = modifier
        return if (actual in recommendedModifiers) {
            null
        } else {
            accessModifierMismatch(
                modifier = actual.toString(),
                recommended = recommendedModifiers.map { it.toString() },
                annotation = annotation
            )
        }
    }

    private companion object {

        /**
         * The name of the parameter of [ContractFor] that gives the receptor annotation
         * required by the contract.
         */
        const val handlerParameter = "handler"

        /**
         * The access modifiers that the runtime recommends for receptors of all kinds,
         * in the order it lists them.
         */
        val recommendedModifiers: List<AccessModifier> = listOf(
            AccessModifier.PACKAGE_PRIVATE,
            AccessModifier.KOTLIN_INTERNAL,
            AccessModifier.PROTECTED_CONTRACT
        )
    }
}
