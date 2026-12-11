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

import com.google.devtools.ksp.getAllSuperTypes
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.KSTypeAlias
import com.google.devtools.ksp.symbol.KSTypeArgument
import com.google.devtools.ksp.symbol.KSTypeParameter
import com.google.devtools.ksp.symbol.Variance
import io.spine.tools.java.reference
import java.util.Optional
import kotlin.reflect.KClass

/**
 * Looks at the types of the code the way the runtime does, after the code is compiled.
 *
 * The runtime has no type aliases, and sees a type variable as its first bound.
 *
 * @param resolver The resolver of the current round.
 */
internal class JvmTypes(private val resolver: Resolver) {

    /**
     * Obtains the type which the given one has at runtime, with its type arguments.
     *
     * A type alias gives the type it stands for. A type variable gives its first bound
     * which is a class, or the first of the bounds if all of them are interfaces.
     * Any other type is returned as is.
     */
    fun erase(type: KSType): KSType = when (val declaration = type.declaration) {
        is KSTypeAlias -> erase(expand(type, declaration))
        is KSTypeParameter -> {
            val bounds = declaration.bounds.map { erase(it.resolve()) }.toList()
            bounds.firstOrNull { !it.isInterface }
                ?: bounds.firstOrNull()
                ?: resolver.builtIns.anyType
        }
        else -> type
    }

    /**
     * Tells if the given type is the given class or derives from it.
     */
    fun isSubtype(type: KSType, cls: KClass<*>): Boolean =
        isSubtype(type, setOf(cls.java.canonicalName))

    /**
     * Tells if the given type is one of the classes with the given qualified names,
     * or derives from one of them.
     *
     * A type variable derives from a class if any of its bounds does.
     * A supertype declared via a type alias is the class for which the alias stands.
     */
    fun isSubtype(type: KSType, classes: Set<String>): Boolean =
        when (val declaration = type.declaration) {
            is KSTypeAlias -> isSubtype(expand(type, declaration), classes)
            is KSTypeParameter -> declaration.bounds.any { isSubtype(it.resolve(), classes) }
            is KSClassDeclaration ->
                declaration.fullName in classes ||
                        declaration.getAllSuperTypes().any {
                            it.declaration.actualClass()?.fullName in classes
                        }
            else -> false
        }

    /**
     * Obtains the elements of the given type, one per type parameter of its class.
     *
     * For example, `Pair<TaskCreated, Optional<TaskAssigned>>` has the elements `TaskCreated`
     * and `TaskAssigned`. If an element is an `Optional`, its type argument is taken instead,
     * one level deep.
     *
     * Only the type parameters of the class itself count. So a class which extends
     * `ArrayList<TaskCreated>` and has no type parameters has no elements.
     *
     * @param type The [erased][erase] type.
     * @return the bounds of each element: an element derives from a class if any of
     *   its bounds does.
     */
    fun elements(type: KSType): List<List<KSType>> =
        argumentBounds(type).map { bounds ->
            val optional = bounds.firstOrNull()
                ?.let(::erase)
                ?.takeIf { it.isOptional() }
            optional?.let { argumentBounds(it).first() } ?: bounds
        }

    /**
     * Obtains the upper bounds of the type arguments of the given type.
     *
     * The bounds of an argument are its type and, for a wildcard, the bounds of
     * the type parameter. An `in` projection has no upper bound.
     */
    private fun argumentBounds(type: KSType): List<List<KSType>> =
        type.declaration.typeParameters.mapIndexed { index, parameter ->
            val argument = type.arguments.getOrNull(index)
            val own = listOfNotNull(argument?.type?.resolve())
            when (argument?.variance) {
                Variance.INVARIANT -> own
                Variance.CONTRAVARIANT -> emptyList()
                else -> own + parameter.bounds.map { it.resolve() }
            }
        }

    /**
     * Obtains the type for which the given type, declared via the given alias, stands.
     *
     * The type is nullable if either the use of the alias or the aliased type is.
     */
    private fun expand(type: KSType, alias: KSTypeAlias): KSType {
        val arguments = alias.typeParameters
            .map { it.name.asString() }
            .zip(type.arguments)
            .toMap()
        val expanded = substitute(alias.type.resolve(), arguments)
        return if (type.isMarkedNullable) expanded.makeNullable() else expanded
    }

    /**
     * Replaces the type variables among the arguments of the given type, recursively,
     * with the given [arguments] of a type alias.
     */
    private fun substitute(type: KSType, arguments: Map<String, KSTypeArgument>): KSType =
        if (arguments.isEmpty() || type.arguments.isEmpty()) {
            type
        } else {
            type.replace(type.arguments.map { substitute(it, arguments) })
        }

    private fun substitute(
        argument: KSTypeArgument,
        arguments: Map<String, KSTypeArgument>
    ): KSTypeArgument {
        val type = argument.type?.resolve() ?: return argument
        val actual = (type.declaration as? KSTypeParameter)?.let { arguments[it.name.asString()] }
        return when {
            actual == null -> argumentOf(substitute(type, arguments), argument.variance)
            argument.variance == Variance.INVARIANT -> actual
            else -> actual.type?.let { argumentOf(it.resolve(), argument.variance) } ?: actual
        }
    }

    private fun argumentOf(type: KSType, variance: Variance): KSTypeArgument =
        resolver.getTypeArgument(resolver.createKSTypeReferenceFromKSType(type), variance)
}

/**
 * The qualified name of the class of this type, or `null` if the type has no such name.
 */
internal val KSType.className: String?
    get() = declaration.fullName

/**
 * Tells if this type is an interface.
 */
internal val KSType.isInterface: Boolean
    get() = (declaration as? KSClassDeclaration)?.classKind == ClassKind.INTERFACE

/**
 * Tells if this type is `Optional`, whose type argument the runtime takes instead of
 * the class itself when it looks at the elements of a type.
 */
internal fun KSType.isOptional(): Boolean = className == optionalClass

/**
 * Tells if this type, the types it is made of, and the supertypes of their classes
 * are resolved.
 *
 * A type is not resolved, for example, when another processor generates it
 * in a later round.
 *
 * @param visited The type variables already visited, so that the function ends for
 *   the ones that refer to themselves, such as `T : Comparable<T>`.
 */
internal fun KSType.isResolved(visited: MutableSet<KSTypeParameter> = mutableSetOf()): Boolean {
    if (isError) {
        return false
    }
    val parts = when (val type = declaration) {
        is KSTypeAlias -> sequenceOf(type.type)
        is KSTypeParameter -> if (visited.add(type)) type.bounds else emptySequence()
        else -> emptySequence()
    }
    val arguments = arguments.asSequence().mapNotNull { it.type }
    return (declaration as? KSClassDeclaration)?.hasResolvedSupertypes() != false &&
            (parts + arguments).all { it.resolve().isResolved(visited) }
}

/**
 * The qualified name of the `Optional` class.
 */
private val optionalClass: String = Optional::class.java.reference
