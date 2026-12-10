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
 * the nullable ones, the arguments of the types, and the types for which aliases stand.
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
         * Obtains the value classes in the given type, its type arguments, and the type
         * for which it stands if it is declared via a type alias.
         */
        fun valueClassesOf(type: KSType): List<KSClassDeclaration> {
            val declaration = type.declaration
            val own = when {
                declaration is KSTypeAlias -> valueClassesOf(declaration.type.resolve())
                declaration is KSClassDeclaration && declaration.isValue -> listOf(declaration)
                else -> emptyList()
            }
            val ofArguments = type.arguments
                .mapNotNull { it.type?.resolve() }
                .flatMap { valueClassesOf(it) }
            return own + ofArguments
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
