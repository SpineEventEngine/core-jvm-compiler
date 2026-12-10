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
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.KSTypeAlias
import com.google.devtools.ksp.symbol.KSTypeParameter
import com.google.devtools.ksp.symbol.Modifier
import io.spine.string.Diags.backtick

/**
 * The Kotlin value classes which a receptor takes or returns.
 *
 * Receptors must take and return signal types directly, so that their contract is visible
 * in their signatures. A value class which wraps a signal is compiled to the type of
 * the signal, so the runtime would accept such a receptor, but the compile-time check
 * rejects it.
 *
 * Value classes are looked for in the types of the parameters and the result, including
 * the nullable ones, the arguments of the types, and the types for which aliases stand,
 * with the arguments the aliases use.
 *
 * @param function The receptor function, whose types are resolved.
 */
internal class ValueClasses(function: KSFunctionDeclaration) {

    /**
     * The value classes among the types of the parameters, in the order of the parameters.
     */
    private val taken: List<KSClassDeclaration> = (
            function.contextParameters.map { it.type } +
                    listOfNotNull(function.extensionReceiver) +
                    function.parameters.map { it.type }
            ).flatMap { valueClassesOf(it.resolve()) }
        .distinct()

    /**
     * The value classes in the type of the result.
     */
    private val returned: List<KSClassDeclaration> =
        function.returnType?.let { valueClassesOf(it.resolve()).distinct() }.orEmpty()

    /**
     * Tells if the function takes or returns a value class.
     */
    val found: Boolean
        get() = taken.isNotEmpty() || returned.isNotEmpty()

    /**
     * Describes the receptor which takes or returns value classes.
     *
     * @param reference The reference to the receptor, wrapped in backticks.
     */
    fun error(reference: String): String {
        val actions = listOfNotNull(
            "takes".withClasses(taken),
            "returns".withClasses(returned)
        ).joinToString(" and ")
        val signal = if ((taken + returned).distinct().size == 1) "a signal" else "signals"
        return "The function $reference $actions in place of $signal." +
                " Receptors must take and return signal types directly," +
                " so that their contract is visible in their signatures."
    }

    private companion object {

        /**
         * Obtains the value classes in the given type and its type arguments.
         *
         * A type declared via a type alias is replaced with the type for which the alias
         * stands, in which the parameters of the alias are replaced with the given
         * arguments. An argument which the alias does not use is not searched.
         *
         * @param type The type to search.
         * @param arguments Find the value classes in the arguments which replace
         *   the type parameters of an enclosing alias, by the names of the parameters.
         */
        fun valueClassesOf(
            type: KSType,
            arguments: Map<String, () -> List<KSClassDeclaration>> = emptyMap()
        ): List<KSClassDeclaration> {
            val declaration = type.declaration
            val typeArguments = type.arguments.map { it.type?.resolve() }
            return when {
                declaration is KSTypeParameter ->
                    arguments[declaration.name.asString()]?.invoke().orEmpty()
                declaration is KSTypeAlias -> {
                    val substituted = declaration.typeParameters
                        .zip(typeArguments)
                        .mapNotNull { (parameter, argument) ->
                            argument?.let {
                                parameter.name.asString() to { valueClassesOf(it, arguments) }
                            }
                        }
                        .toMap()
                    valueClassesOf(declaration.type.resolve(), substituted)
                }
                else -> {
                    val own = if (declaration is KSClassDeclaration && declaration.isValue) {
                        listOf(declaration)
                    } else {
                        emptyList()
                    }
                    own + typeArguments.filterNotNull().flatMap { valueClassesOf(it, arguments) }
                }
            }
        }

        /**
         * Tells if this is a value class.
         *
         * A class declared with the deprecated `inline` modifier has [Modifier.INLINE]
         * rather than [Modifier.VALUE].
         */
        val KSClassDeclaration.isValue: Boolean
            get() = Modifier.VALUE in modifiers || Modifier.INLINE in modifiers

        /**
         * Joins this verb with the names of the given value classes, or returns `null`
         * if there are none.
         */
        fun String.withClasses(classes: List<KSClassDeclaration>): String? = when (classes.size) {
            0 -> null
            1 -> "$this the value class ${classes.single().quotedName}"
            else -> "$this the value classes ${classes.joinToString { it.quotedName }}"
        }

        /**
         * The qualified name of this class, wrapped in backticks.
         */
        val KSClassDeclaration.quotedName: String
            get() = backtick(fullName ?: simpleName.asString())
    }
}
