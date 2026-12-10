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
import com.google.devtools.ksp.getDeclaredFunctions
import com.google.devtools.ksp.getVisibility
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.KSValueParameter
import com.google.devtools.ksp.symbol.Modifier
import com.google.devtools.ksp.symbol.Origin
import com.google.devtools.ksp.symbol.Visibility
import io.spine.server.model.AccessModifier

/**
 * The signature of a method to which a function is compiled.
 *
 * @property function The function.
 * @property owner The class with the method.
 * @property valueParameters The parameters of the function which the method takes.
 *   The overloads generated for a function annotated with [JvmOverloads] take only some
 *   of them. See [JvmSignature.of].
 * @param resolver The resolver of the current round.
 * @param types Gives the types the runtime sees.
 */
internal class JvmSignature private constructor(
    val function: KSFunctionDeclaration,
    val owner: KSClassDeclaration,
    val valueParameters: List<KSValueParameter>,
    private val resolver: Resolver,
    private val types: JvmTypes
) {

    /**
     * The qualified name of the class from which all the classes derive.
     */
    private val anyClass: String? = resolver.builtIns.anyType.className

    /**
     * The types of the parameters as declared in the code, in the order of
     * the parameters of the method.
     */
    private val declaredParameters: List<KSType> =
        function.methodParameters(valueParameters)

    /**
     * The result type as declared in the code.
     */
    private val declaredResult: KSType =
        function.returnType?.resolve() ?: resolver.builtIns.unitType

    /**
     * The types in the `throws` clause of the method, as declared in the code.
     *
     * They come from the `throws` clause in Java, and from [Throws] in Kotlin.
     * The KSP function which obtains them is experimental. It reads both sources,
     * so there is no need to repeat this logic here.
     */
    @OptIn(KspExperimental::class)
    private val declaredExceptions: List<KSType> =
        resolver.getJvmCheckedException(function).toList()

    /**
     * Tells if the function is suspending.
     *
     * The method of such a function returns `Object` and has one more parameter,
     * the continuation, so it never matches the rules for receptors.
     */
    val isSuspending: Boolean = Modifier.SUSPEND in function.modifiers

    /**
     * Tells if all the types of the signature are resolved.
     *
     * The rest of the properties can be used only if this one is `true`.
     */
    val isResolved: Boolean
        get() = (declaredParameters + declaredExceptions + declaredResult).all { it.isResolved() }

    /**
     * The types of the parameters of the method.
     */
    val parameters: List<KSType> by lazy { declaredParameters.map(types::erase) }

    /**
     * The type of the result of the method.
     */
    val result: KSType by lazy { types.erase(declaredResult) }

    /**
     * Tells if the method is `void`.
     *
     * A function returning `Unit?` is compiled to a method returning an object.
     */
    val isVoid: Boolean
        get() = result.className == resolver.builtIns.unitType.className && !result.isMarkedNullable

    /**
     * The types of the exceptions the method declares.
     */
    val exceptions: List<KSType> by lazy { declaredExceptions.map(types::erase) }

    /**
     * The access modifier of the method, as the runtime tells it.
     *
     * The runtime treats a `public` function of an `internal` or `private` Kotlin class as
     * an `internal` one.
     */
    val modifier: AccessModifier
        get() = when (function.methodVisibility) {
            Visibility.PRIVATE -> AccessModifier.PRIVATE
            Visibility.JAVA_PACKAGE -> AccessModifier.PACKAGE_PRIVATE
            Visibility.INTERNAL -> AccessModifier.KOTLIN_INTERNAL
            Visibility.PROTECTED ->
                if (overridesInherited()) {
                    AccessModifier.PROTECTED_CONTRACT
                } else {
                    AccessModifier.PROTECTED
                }
            else ->
                if (!function.isJava && owner.isHidden) {
                    AccessModifier.KOTLIN_INTERNAL
                } else {
                    AccessModifier.PUBLIC
                }
        }

    /**
     * Tells if a superclass declares a method with the same name and with parameters
     * of the same types or of their supertypes.
     *
     * The runtime looks for such methods rather than for the overridden ones. It also requires
     * the found method to be marked with [ContractFor][io.spine.core.ContractFor].
     * This requirement is left to the runtime.
     */
    private fun overridesInherited(): Boolean {
        val name = function.jvmName
        return owner.superclasses()
            .filterNot { it.fullName == anyClass }
            .flatMap { it.getDeclaredFunctions() }
            .filter { it.jvmName == name }
            .any { acceptsParametersOf(it) }
    }

    /**
     * The name of the method of this function, which [JvmName] may set.
     *
     * The function which obtains it is experimental. It applies the rules of the Kotlin
     * compiler, which would otherwise have to be repeated here.
     */
    @OptIn(KspExperimental::class)
    private val KSFunctionDeclaration.jvmName: String
        get() = resolver.getJvmName(this) ?: simpleName.asString()

    private fun acceptsParametersOf(inherited: KSFunctionDeclaration): Boolean {
        val accepted = inherited.methodParameters(inherited.parameters).map(types::erase)
        return accepted.size == parameters.size &&
                parameters.zip(accepted).all { (own, type) ->
                    type.className == anyClass ||
                            types.isSubtype(own, setOfNotNull(type.className))
                }
    }

    /**
     * Obtains the types of the parameters of the method of this function which takes
     * the given parameters of the function.
     *
     * They are the types of the context parameters, the receiver, and the given parameters.
     * A `vararg` parameter is compiled to an array.
     */
    private fun KSFunctionDeclaration.methodParameters(
        valueParameters: List<KSValueParameter>
    ): List<KSType> =
        contextParameters.map { it.type.resolve() } +
                listOfNotNull(extensionReceiver?.resolve()) +
                valueParameters.map {
                    if (it.isVararg) resolver.builtIns.arrayType else it.type.resolve()
                }

    companion object {

        /**
         * Obtains the signatures of the methods to which the given function of
         * the given class is compiled.
         *
         * For a function annotated with [JvmOverloads], the Kotlin compiler also generates
         * an overload for each parameter with a default value, starting from the last one.
         * Each overload drops this parameter and the ones with default values after it,
         * and has the annotations of the function, so the runtime checks it too.
         */
        fun of(
            function: KSFunctionDeclaration,
            owner: KSClassDeclaration,
            resolver: Resolver,
            types: JvmTypes
        ): List<JvmSignature> = function.overloadedParameters().map {
            JvmSignature(
                function = function,
                owner = owner,
                valueParameters = it,
                resolver = resolver,
                types = types
            )
        }

        /**
         * Obtains the parameters taken by each of the methods of this function,
         * starting from all of them.
         */
        private fun KSFunctionDeclaration.overloadedParameters(): List<List<KSValueParameter>> {
            if (!hasAnnotation(JvmOverloads::class.java)) {
                return listOf(parameters)
            }
            val defaults = parameters.filter { it.hasDefault }
            return (0..defaults.size).map { dropped ->
                val omitted = defaults.takeLast(dropped).toSet()
                parameters.filterNot { it in omitted }
            }
        }
    }
}

/**
 * Tells if this function is declared in Java.
 */
internal val KSFunctionDeclaration.isJava: Boolean
    get() = origin == Origin.JAVA || origin == Origin.JAVA_LIB

/**
 * The visibility of the method of this function.
 *
 * An override in Kotlin has the visibility of the overridden function unless it declares
 * its own, while a method in Java always has the one it declares.
 */
private val KSFunctionDeclaration.methodVisibility: Visibility
    get() = when {
        !isJava -> getVisibility()
        Modifier.PUBLIC in modifiers -> Visibility.PUBLIC
        Modifier.PROTECTED in modifiers -> Visibility.PROTECTED
        Modifier.PRIVATE in modifiers -> Visibility.PRIVATE
        else -> Visibility.JAVA_PACKAGE
    }

/**
 * Tells if this class is `internal` or `private`.
 */
private val KSClassDeclaration.isHidden: Boolean
    get() = getVisibility() in setOf(Visibility.INTERNAL, Visibility.PRIVATE)
