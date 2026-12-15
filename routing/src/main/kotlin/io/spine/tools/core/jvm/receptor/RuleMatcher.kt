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

import com.google.devtools.ksp.symbol.KSType
import io.spine.base.CommandMessage
import io.spine.server.model.ParamRule
import io.spine.server.model.ParamsRule
import io.spine.server.model.ReceptorRules
import io.spine.server.model.ResultRule
import io.spine.server.model.ResultShape
import io.spine.server.model.TypeMatch
import kotlin.reflect.KClass

/**
 * Matches the signatures of receptors with the [rules][ReceptorRules], the way
 * the runtime does.
 *
 * @param types Gives the types the runtime sees.
 */
internal class RuleMatcher(private val types: JvmTypes) {

    /**
     * Tells if the first parameter in the given signature is a command.
     */
    fun firstIsCommand(signature: JvmSignature): Boolean =
        parameterIs(signature, index = 0, cls = CommandMessage::class)

    /**
     * Tells if the parameter at the given index in the given signature is
     * the given class or derives from it.
     *
     * Returns `false` if there is no such parameter.
     */
    fun parameterIs(signature: JvmSignature, index: Int, cls: KClass<*>): Boolean =
        signature.parameters.getOrNull(index)?.let { it isA cls } == true

    /**
     * Tells if the given rules allow the parameters in the given signature.
     */
    fun allowsParameters(rules: ReceptorRules, signature: JvmSignature): Boolean =
        !signature.isSuspending && rules.params.any { it.matches(signature.parameters) }

    private fun ParamsRule.matches(parameters: List<KSType>): Boolean =
        params.size == parameters.size &&
                params.zip(parameters).all { (rule, parameter) -> rule.matches(parameter) }

    private fun ParamRule.matches(parameter: KSType): Boolean = when (match) {
        TypeMatch.IMPLEMENTING -> !parameter.isInterface && parameter isA type
        TypeMatch.EXACTLY -> parameter.className == type.java.canonicalName
    }

    /**
     * Tells if the given rules allow the result in the given signature.
     *
     * If the rules list no results, the method must be `void`.
     */
    fun allowsResult(rules: ReceptorRules, signature: JvmSignature): Boolean {
        val result = signature.result
        return when {
            signature.isSuspending -> false
            rules.results.isEmpty() -> signature.isVoid
            !rules.mayReturnIgnored && result.hasIgnored() -> false
            else -> rules.results.any { it.matches(result) } &&
                    rules.prohibitedResults.none { it.matches(result) }
        }
    }

    /**
     * Tells if this type is one of the results that are never posted, or has one of
     * them among its elements.
     */
    private fun KSType.hasIgnored(): Boolean {
        val messages = if (declaration.typeParameters.isEmpty()) {
            listOf(this)
        } else {
            types.elements(this).mapNotNull { it.firstOrNull() }
        }
        return messages.any { types.erase(it).className in ignoredResults }
    }

    /**
     * Tells if the given result has the shape of this rule, and all its elements
     * are of the type of the rule.
     *
     * Like at runtime, the elements are the type arguments of the result itself, not of
     * its supertypes. So an `Iterable` class without type parameters matches a rule for
     * any type of messages, be it a rule for the allowed or for the prohibited results.
     */
    private fun ResultRule.matches(result: KSType): Boolean = when (shape) {
        ResultShape.SINGLE -> result isA type
        ResultShape.ITERABLE -> types.isSubtype(result, iterables) && result.hasOnly(type)
        ResultShape.OPTIONAL -> result.isOptional() && result.hasOnly(type)
    }

    private fun KSType.hasOnly(type: KClass<*>): Boolean =
        types.elements(this).all { bounds -> bounds.any { it isA type } }

    /**
     * Tells if this type is the given class or derives from it.
     */
    private infix fun KSType.isA(cls: KClass<*>): Boolean =
        types.isSubtype(this, cls)

    private companion object {

        /**
         * The qualified names of the `Iterable` interface: the Kotlin one, and the Java one,
         * which KSP may give for a class from a library.
         */
        private val iterables: Set<String> = setOf(
            checkNotNull(Iterable::class.qualifiedName),
            Iterable::class.java.canonicalName
        )

        /**
         * The qualified names of the types of the results that are never posted.
         */
        private val ignoredResults: Set<String> =
            ReceptorRules.ignoredResults.map { it.javaClass.canonicalName }.toSet()
    }
}
