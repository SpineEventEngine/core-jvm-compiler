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

import com.google.devtools.ksp.KspExperimental
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.KSType
import io.spine.server.model.AccessModifier
import io.spine.server.model.ReceptorRules
import io.spine.server.model.SignatureMismatchException
import io.spine.server.model.accessModifierMismatch
import io.spine.server.model.parametersMismatch
import io.spine.server.model.prohibitedException
import io.spine.server.model.returnTypeMismatch

/**
 * Reports the receptors whose signatures break the [rules][ReceptorRules] of
 * their annotations.
 *
 * The check applies the same rules as the runtime and uses the same texts:
 *
 *  1. The type of the result, the types of the parameters, and the exceptions a receptor
 *     declares must match the rules. Otherwise, the runtime rejects the class with
 *     [SignatureMismatchException], so the problems are reported as one error.
 *  2. The access modifier should be one of the recommended ones. Otherwise, the runtime
 *     logs a warning, so the problem is reported as a warning. If the receptor has errors
 *     too, the warning is listed after them, as the runtime does.
 *
 * The runtime looks only at the methods declared in the class whose model it builds. So
 * the receptors of abstract classes are not checked: a concrete class has to override them,
 * and the overriding functions are checked instead.
 *
 * The runtime requires the entity state taken by a subscriber to be declared with
 * the `(entity)` option. The code has no trace of the option, but by default the CoreJvm
 * Compiler makes only such messages implement [EntityState][io.spine.base.EntityState].
 * So the check requires only the interface, and leaves the option to the runtime.
 *
 * The runtime has no suppression for wrong signatures, so there is none here.
 *
 * @param resolver The resolver of the current round.
 * @param logger The logger to report errors and warnings to.
 */
internal class SignatureCheck(
    private val resolver: Resolver,
    private val logger: KSPLogger
) {
    private val types = JvmTypes(resolver)
    private val matcher = RuleMatcher(types)

    /**
     * Checks the signature of the given function of the [owner] class, which derives from
     * the [base] class.
     *
     * @param function The function, which has no problem of the placement.
     * @param owner The class with the method of the function.
     * @param base The base class of the owner.
     * @param annotation The receptor annotation of the function.
     * @return `false` if a type in the signature is not resolved yet, so the function
     *   is to be checked again in the next round, `true` otherwise.
     */
    fun check(
        function: KSFunctionDeclaration,
        owner: KSClassDeclaration,
        base: BaseClass,
        annotation: Class<out Annotation>
    ): Boolean {
        if (!owner.isConcrete) {
            return true
        }
        val signatures = JvmSignature.of(
            function = function,
            owner = owner,
            resolver = resolver,
            types = types
        )
        val resolved = signatures.all { it.isResolved }
        if (resolved) {
            signatures.forEach { report(base = base, signature = it, annotation = annotation) }
        }
        return resolved
    }

    /**
     * Reports the problems with the given signature, if any.
     */
    private fun report(
        base: BaseClass,
        signature: JvmSignature,
        annotation: Class<out Annotation>
    ) {
        val rules = ReceptorRules.of(annotation.kotlin, matcher.firstIsCommand(signature))
        val name = annotation.simpleName
        // The order is the one in which the runtime lists the problems.
        val errors = listOfNotNull(
            returnTypeMismatch(name).takeUnless { matcher.allowsResult(rules, signature) },
            parametersMismatch(name).takeUnless { matcher.allowsParameters(rules, signature) },
            rules.prohibitedExceptionOf(signature)
        )
        val warnings = listOfNotNull(signature.modifierMismatch(name))
        if (errors.isNotEmpty()) {
            val message = base.signatureError(
                signature = signature,
                errors = errors,
                warnings = warnings
            )
            logger.error(message, signature.function)
        } else if (warnings.isNotEmpty()) {
            logger.warn(signatureWarning(signature, warnings), signature.function)
        }
    }

    /**
     * Describes the exceptions of the given signature which these rules prohibit,
     * or returns `null` if there are none.
     */
    private fun ReceptorRules.prohibitedExceptionOf(signature: JvmSignature): String? {
        val allowed = allowedThrowable
        val prohibited = signature.exceptions
            .filterNot { allowed != null && types.isSubtype(it, allowed) }
            .map { it.javaName() }
        return when {
            prohibited.isEmpty() -> null
            allowed == null -> prohibitedException(prohibited)
            else -> prohibitedException(prohibited, allowed.java.name)
        }
    }

    /**
     * Obtains the name of the Java class of this type, as [Class.getName] gives it.
     *
     * KSP gives some classes of Java, such as [Throwable], as classes of Kotlin. The function
     * which maps their names back is marked as experimental. It saves from repeating
     * the mapping of the Kotlin compiler here.
     */
    @OptIn(KspExperimental::class)
    private fun KSType.javaName(): String {
        val mapped = declaration.qualifiedName?.let(resolver::mapKotlinNameToJava)
        return mapped?.asString()
            ?: (declaration as? KSClassDeclaration)?.binaryName
            ?: declaration.simpleName.asString()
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
         * The access modifiers which the runtime recommends for receptors of all kinds,
         * in the order it lists them.
         */
        val recommendedModifiers: List<AccessModifier> = listOf(
            AccessModifier.PACKAGE_PRIVATE,
            AccessModifier.KOTLIN_INTERNAL,
            AccessModifier.PROTECTED_CONTRACT
        )
    }
}
