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
import com.google.devtools.ksp.getClassDeclarationByName
import com.google.devtools.ksp.getDeclaredFunctions
import com.google.devtools.ksp.getVisibility
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.KSTypeParameter
import com.google.devtools.ksp.symbol.KSValueParameter
import com.google.devtools.ksp.symbol.Modifier
import com.google.devtools.ksp.symbol.Nullability
import com.google.devtools.ksp.symbol.Origin
import com.google.devtools.ksp.symbol.Variance
import com.google.devtools.ksp.symbol.Visibility
import io.spine.server.model.AccessModifier

/**
 * The signature of a method to which a function is compiled.
 *
 * @property function The function.
 * @property owner The class with the method. It is not always the class that declares
 *   the function: a function of a companion object annotated with [JvmStatic] is compiled
 *   to a method of the companion object and to a static method of the enclosing class.
 *   See [methodOwners].
 * @param resolver The resolver of the current round.
 * @param types Gives the types the runtime sees.
 * @param omitted The parameters that the method omits. They are the parameters with default
 *   values that an overload generated for [JvmOverloads] drops. The method of the function
 *   itself omits none.
 */
internal class JvmSignature(
    val function: KSFunctionDeclaration,
    val owner: KSClassDeclaration,
    private val resolver: Resolver,
    private val types: JvmTypes,
    omitted: Set<KSValueParameter> = emptySet()
) {

    /**
     * The qualified name of the class from which all the classes derive.
     */
    private val anyClass: String? = resolver.builtIns.anyType.className

    /**
     * The types of the parameters as declared in the code, in the order of
     * the parameters of the method.
     */
    private val declaredParameters: List<KSType> = function.methodParameters(omitted)

    /**
     * The result type as declared in the code.
     */
    private val declaredResult: KSType =
        function.returnType?.resolve() ?: resolver.builtIns.unitType

    /**
     * The types in the `throws` clause of the method, as declared in the code.
     *
     * They come from the `throws` clause in Java, and from [Throws] in Kotlin.
     * The KSP function that obtains them is experimental. It reads both sources,
     * but recognizes [Throws] only by its simple name, so the types of an annotation
     * imported under another name are added here.
     */
    @OptIn(KspExperimental::class) // For `Resolver.getJvmCheckedException`.
    private val declaredExceptions: List<KSType> =
        (resolver.getJvmCheckedException(function) + function.aliasedThrows())
            .distinctBy { it.className }
            .toList()

    /**
     * Tells if the function is suspending.
     *
     * The method of such a function returns `Object` and has one more parameter,
     * the continuation, so it never matches the rules for receptors.
     */
    val isSuspending: Boolean = Modifier.SUSPEND in function.modifiers

    /**
     * Tells if all the types of the signature are resolved, together with the types of
     * the parameters of the methods among which the runtime looks for the [contract].
     *
     * The rest of the properties can be used only if this one is `true`.
     */
    val isResolved: Boolean
        get() {
            val own = declaredParameters + declaredExceptions + declaredResult
            val candidates = contractCandidates.flatMap { it.declaredParameters }
            return (own + candidates).all { it.isResolved() }
        }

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
     * A function returning `Unit` is compiled to a `void` method, unless the result is
     * `Unit?` or a type variable. This holds for a function that overrides one with
     * a generic result too: the compiler adds a synthetic bridge method returning `Object`,
     * which the runtime skips.
     *
     * A Java method returning `kotlin.Unit` is not `void` either. Its result is told from
     * the one of a `void` method by its platform nullability. If a nullability annotation
     * marks the result as not `null`, the two cannot be told apart, and this case
     * is not handled.
     */
    val isVoid: Boolean
        get() = declaredResult.declaration !is KSTypeParameter &&
                result.className == resolver.builtIns.unitType.className &&
                result.nullability == Nullability.NOT_NULL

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
                if (contract != null) {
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
     * The name of the method.
     */
    val name: String
        get() = function.jvmName

    /**
     * The signature of the method of a superclass that the runtime takes for the contract
     * that this method fulfills, or `null` if there is none.
     *
     * The runtime looks for a method with the same name and with parameters of the same types
     * or of their supertypes, rather than for the overridden one. It takes the first such
     * method, starting from the closest superclass. The runtime also requires the found
     * method to be marked with [ContractFor][io.spine.core.ContractFor], which is checked
     * by [SignatureCheck].
     */
    val contract: JvmSignature? by lazy {
        contractCandidates.firstOrNull { acceptsParametersOf(it) }
    }

    /**
     * The signatures of the methods of the superclasses with the name of this method,
     * from the closest superclass to the most distant one, among which the runtime looks
     * for the [contract].
     *
     * A function annotated with [JvmOverloads] gives a method for each of its overloads too,
     * which may fulfill a contract with fewer parameters.
     *
     * The runtime looks for the contract only of a `protected` method, so there are none
     * for any other method.
     */
    private val contractCandidates: List<JvmSignature> by lazy {
        if (function.methodVisibility != Visibility.PROTECTED) {
            return@lazy emptyList()
        }
        owner.superclasses()
            .filterNot { it.fullName == anyClass }
            .flatMap { cls -> cls.getDeclaredFunctions().map { it to cls } }
            .filter { (inherited, _) -> inherited.jvmName == name }
            .flatMap { (inherited, cls) ->
                inherited.overloads().map { omitted ->
                    JvmSignature(
                        function = inherited,
                        owner = cls,
                        resolver = resolver,
                        types = types,
                        omitted = omitted
                    )
                }
            }
            .toList()
    }

    /**
     * The name of the method of this function, which [JvmName] may set.
     *
     * The function that obtains it is experimental. It applies the rules of the Kotlin
     * compiler, which would otherwise have to be repeated here.
     */
    @OptIn(KspExperimental::class) // For `Resolver.getJvmName`.
    private val KSFunctionDeclaration.jvmName: String
        get() = resolver.getJvmName(this) ?: simpleName.asString()

    private fun acceptsParametersOf(candidate: JvmSignature): Boolean {
        val accepted = candidate.parameters
        return accepted.size == parameters.size &&
                parameters.zip(accepted).all { (own, type) ->
                    type.className == anyClass ||
                            types.isSubtype(own, setOfNotNull(type.className))
                }
    }

    /**
     * Obtains the types of the parameters of the method of this function.
     *
     * They are the [types declared in the code][methodParameterTypes], except that
     * a `vararg` parameter is compiled to an array.
     *
     * @param omitted The parameters that the method omits.
     */
    private fun KSFunctionDeclaration.methodParameters(
        omitted: Set<KSValueParameter>
    ): List<KSType> {
        val vararg = parameters.firstOrNull { it.isVararg }
        val omittedTypes = omitted.map { it.type }
        return methodParameterTypes
            .filterNot { type -> omittedTypes.any { it === type } }
            .map { if (vararg != null && it === vararg.type) arrayOf(vararg) else it.resolve() }
    }

    /**
     * Obtains the type of the array to which the given `vararg` parameter is compiled.
     *
     * A parameter of a non-null primitive type is compiled to an array of primitives,
     * such as [IntArray]. A parameter of any other type is compiled to an [Array].
     */
    private fun arrayOf(parameter: KSValueParameter): KSType {
        val element = parameter.type.resolve()
        val primitiveArray = element.className
            ?.takeIf { element.nullability == Nullability.NOT_NULL && it in primitiveTypes }
            ?.let { resolver.getClassDeclarationByName("${it}Array") }
            ?.asStarProjectedType()
        return primitiveArray ?: resolver.builtIns.arrayType.replace(
            listOf(resolver.getTypeArgument(parameter.type, Variance.INVARIANT))
        )
    }

    private companion object {

        /**
         * The qualified names of the primitive Kotlin types.
         */
        val primitiveTypes: Set<String?> = setOf(
            Boolean::class, Byte::class, Char::class, Short::class,
            Int::class, Long::class, Float::class, Double::class
        ).mapTo(mutableSetOf()) { it.qualifiedName }
    }
}

/**
 * Obtains the parameters that the methods of this function omit, one set per method,
 * starting from the method that takes all the parameters, which omits none.
 *
 * For a Kotlin function annotated with [JvmOverloads], the compiler generates an overload
 * for each parameter with a default value. The overload drops the parameter together with
 * the parameters with default values that follow it.
 */
private fun KSFunctionDeclaration.overloads(): List<Set<KSValueParameter>> {
    val defaults = parameters
        .filter { it.hasDefault }
        .takeIf { !isJava && annotations.any { it.isOf(JvmOverloads::class.java) } }
        .orEmpty()
    return (0..defaults.size).map { defaults.takeLast(it).toSet() }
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

/**
 * Obtains the exceptions listed by the [Throws] annotations of this function that are
 * imported under another name.
 */
private fun KSFunctionDeclaration.aliasedThrows(): Sequence<KSType> =
    annotations
        .filter { it.shortName.asString() != Throws::class.simpleName }
        .filter { it.isOf(Throws::class.java) }
        .flatMap { it.arguments }
        .flatMap { (it.value as? List<*>).orEmpty() }
        .filterIsInstance<KSType>()
