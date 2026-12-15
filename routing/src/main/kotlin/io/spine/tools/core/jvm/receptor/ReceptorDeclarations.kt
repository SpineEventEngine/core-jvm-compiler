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
import com.google.devtools.ksp.getDeclaredFunctions
import com.google.devtools.ksp.getDeclaredProperties
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.KSPropertyAccessor
import com.google.devtools.ksp.symbol.KSPropertyDeclaration
import com.google.devtools.ksp.symbol.KSPropertyGetter
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.KSTypeAlias
import com.google.devtools.ksp.symbol.KSTypeParameter
import com.google.devtools.ksp.symbol.KSTypeReference
import com.google.devtools.ksp.symbol.Modifier
import com.google.protobuf.Message
import io.spine.server.model.PropertyAccessor
import io.spine.server.model.Receptors
import io.spine.tools.java.reference

/**
 * The qualified name of the interface which all Protobuf messages implement.
 */
private val messageClass: String = Message::class.java.reference

/**
 * The prefix of the names of properties for which the Kotlin compiler names
 * the accessors in a special way.
 */
private const val IS_PREFIX = "is"

/**
 * Obtains the receptor annotations of this symbol, in the order of [Receptors.all].
 */
internal val KSAnnotated.receptorAnnotations: List<Class<out Annotation>>
    get() = Receptors.all.filter { hasAnnotation(it) }

/**
 * Tells if this function is compiled to a static method.
 *
 * It is a `static` method of Java, or a Kotlin function annotated with [JvmStatic].
 */
internal val KSFunctionDeclaration.isStatic: Boolean
    get() = Modifier.JAVA_STATIC in modifiers || hasAnnotation(JvmStatic::class.java)

/**
 * A class with a method compiled from a member of this or another class.
 *
 * @property cls The class which has the method.
 * @property isStatic Tells if the method is static.
 */
internal class MethodOwner(val cls: KSClassDeclaration, val isStatic: Boolean)

/**
 * Obtains the classes which have the methods compiled from this function.
 *
 * There are none if the function is not a member of a class.
 *
 * @see KSDeclaration.ownersOfMethods
 */
internal val KSFunctionDeclaration.methodOwners: List<MethodOwner>
    get() = ownersOfMethods(isStatic)

/**
 * Obtains the class with the method of this function, or `null` if the function is
 * not a member of a class.
 *
 * For a function of a companion object annotated with [JvmStatic], it is the enclosing
 * class, which has the static method.
 */
internal val KSFunctionDeclaration.modelClass: KSClassDeclaration?
    get() = methodOwners.lastOrNull()?.cls

/**
 * Obtains the types of the parameters of the method compiled from this function,
 * as declared in the code.
 *
 * They are the types of the context parameters, the receiver, and the parameters
 * of the function, in this order.
 */
internal val KSFunctionDeclaration.methodParameterTypes: List<KSTypeReference>
    get() = contextParameters.map { it.type } +
            listOfNotNull(extensionReceiver) +
            parameters.map { it.type }

/**
 * Obtains the functions compiled to the methods of this class or interface.
 *
 * These are the functions it declares, and the functions of its companion object annotated
 * with [JvmStatic], which are also compiled to static methods of this class.
 */
internal fun KSClassDeclaration.methodFunctions(): Sequence<KSFunctionDeclaration> {
    val companionFunctions = companionObject()
        ?.getDeclaredFunctions()
        .orEmpty()
        .filter { it.isStatic }
    return getDeclaredFunctions() + companionFunctions
}

/**
 * Obtains the methods of this class or interface to which the accessors of properties
 * are compiled.
 *
 * These are the accessors of the properties it declares, and the accessors of
 * the properties of its companion object annotated with [JvmStatic], which are also
 * compiled to static methods of this class.
 */
internal fun KSClassDeclaration.methodAccessors(): Sequence<AccessorMethod> {
    val companionAccessors = companionObject()
        ?.getDeclaredProperties()
        .orEmpty()
        .flatMap { it.accessorMethods }
        .filter { it.owner.isStatic }
    return getDeclaredProperties().flatMap { it.accessorMethods } + companionAccessors
}

/**
 * Obtains the companion object of this class or interface, or `null` if there is none.
 */
private fun KSClassDeclaration.companionObject(): KSClassDeclaration? =
    declarations
        .filterIsInstance<KSClassDeclaration>()
        .firstOrNull { it.isCompanionObject }

/**
 * Obtains the classes which have the methods compiled from this member.
 *
 * It is the declaring class, except for a member of a companion object annotated
 * with [JvmStatic]. Such a member is compiled to two methods with the same annotations:
 * an instance method of the companion object, and a static method of the enclosing class,
 * which comes last. The runtime sees each of them in the model of its class.
 *
 * @param isStatic Tells if this member is a `static` method of Java, or is annotated
 *   with [JvmStatic].
 */
private fun KSDeclaration.ownersOfMethods(isStatic: Boolean): List<MethodOwner> {
    val parent = parentDeclaration as? KSClassDeclaration
    val enclosing = parent?.takeIf { isStatic && it.isCompanionObject }
        ?.parentDeclaration as? KSClassDeclaration
    return listOfNotNull(
        parent?.let { MethodOwner(it, isStatic = isStatic && enclosing == null) },
        enclosing?.let { MethodOwner(it, isStatic = true) }
    )
}

/**
 * Obtains the property of this symbol, if it is a property or an accessor of one,
 * or `null` otherwise.
 *
 * The property itself is given for an annotation put on it without a use-site target.
 * The Kotlin compiler rejects such a receptor annotation.
 */
internal val KSAnnotated.property: KSPropertyDeclaration?
    get() = when (this) {
        is KSPropertyAccessor -> receiver
        is KSPropertyDeclaration -> this
        else -> null
    }

/**
 * A method to which an accessor of a Kotlin property is compiled.
 *
 * @property declaration The declaration of the accessor. KSP gives one for a default
 *   accessor too.
 * @property owner The class which has the method.
 */
internal class AccessorMethod(
    val declaration: KSPropertyAccessor,
    val owner: MethodOwner
) {

    /**
     * The property of the accessor.
     */
    val property: KSPropertyDeclaration = declaration.receiver

    /**
     * The kind of the accessor.
     */
    val kind: PropertyAccessor = declaration.kind

    /**
     * Tells if the Kotlin compiler generates a method for the accessor of a library property,
     * as far as KSP tells.
     *
     * It generates none for an accessor of a property annotated with [JvmField], and for
     * a private default accessor, unless the property is delegated. The runtime does not see
     * the annotations of such an accessor, while KSP gives them.
     *
     * KSP does not tell if an accessor of a library property is a default one. So a private
     * accessor of a property with a backing field is taken for one without a method,
     * even if it has a body.
     *
     * An accessor in the sources is reported whether or not it has a method.
     */
    val isGenerated: Boolean
        get() = when {
            property.isJvmField -> false
            property.isDelegated() -> true
            else -> Modifier.PRIVATE !in declaration.modifiers || !property.hasBackingField
        }
}

/**
 * Tells if this property is annotated with [JvmField], and so is compiled to a field
 * with no accessor methods.
 *
 * The annotation applies to the backing field. KSP gives it as an annotation of the field
 * if the processor enables [backing fields][KSPropertyDeclaration.backingField],
 * as [ReceptorPlacementProcessor] does.
 */
private val KSPropertyDeclaration.isJvmField: Boolean
    get() = backingField?.hasAnnotation(JvmField::class.java) == true

/**
 * The methods to which the accessors of this property are compiled.
 *
 * There are none if the property is not a member of a class.
 *
 * @see KSDeclaration.ownersOfMethods
 */
internal val KSPropertyDeclaration.accessorMethods: List<AccessorMethod>
    get() = accessors.flatMap { it.methods }

/**
 * The accessors of this property, including the default ones.
 */
internal val KSPropertyDeclaration.accessors: List<KSPropertyAccessor>
    get() = listOfNotNull(getter, setter)

/**
 * The methods to which this accessor is compiled.
 *
 * There are none if its property is not a member of a class.
 */
internal val KSPropertyAccessor.methods: List<AccessorMethod>
    get() = receiver.ownersOfMethods(isStatic).map { AccessorMethod(this, owner = it) }

/**
 * The kind of this accessor.
 */
internal val KSPropertyAccessor.kind: PropertyAccessor
    get() = if (this is KSPropertyGetter) PropertyAccessor.GETTER else PropertyAccessor.SETTER

/**
 * Tells if this accessor is annotated with [JvmStatic], by itself or with its property.
 *
 * The annotation put on the property applies to both its accessors, while the one put
 * on an accessor, directly or through the `@get:` or `@set:` use-site target, applies
 * to this accessor only. KSP gives an annotation with such a target as an annotation
 * of the accessor, and not of the property.
 */
private val KSPropertyAccessor.isStatic: Boolean
    get() = hasAnnotation(JvmStatic::class.java) || receiver.hasAnnotation(JvmStatic::class.java)

/**
 * Obtains the name the Kotlin compiler gives by default to the method of this accessor
 * of the property with the given name.
 *
 * The getter of a property whose name starts with `is` has the name of the property,
 * and its setter has `set` in place of `is`, as for `isReady()` and `setReady()`.
 * The prefix does not count if a lowercase Latin letter follows it, as in `issue`.
 */
internal fun PropertyAccessor.defaultJvmName(property: String): String {
    val hasIsPrefix = property.length > IS_PREFIX.length &&
            property.startsWith(IS_PREFIX) &&
            property[IS_PREFIX.length] !in 'a'..'z'
    return when (this) {
        PropertyAccessor.GETTER ->
            if (hasIsPrefix) property else "get${property.capitalizeAscii()}"
        PropertyAccessor.SETTER ->
            if (hasIsPrefix) {
                "set${property.removePrefix(IS_PREFIX)}"
            } else {
                "set${property.capitalizeAscii()}"
            }
    }
}

/**
 * Makes the first character of this string uppercase if it is a Latin letter,
 * as the Kotlin compiler does for the names of accessors.
 */
private fun String.capitalizeAscii(): String =
    if (first() in 'a'..'z') first().uppercaseChar() + drop(1) else this

/**
 * The key which tells this property apart from the other properties.
 *
 * Extension properties declared in the same class for different receivers share
 * the qualified name, so the key also holds the receiver type, as written in the code.
 * A property without a qualified name, such as one of a local class, is its own key.
 */
internal val KSPropertyDeclaration.identity: Any
    get() = fullName
        ?.let { name -> name to extensionReceiver?.toString() }
        ?: this

/**
 * A search for classes in a type, made the way the runtime looks for them in
 * the result type of a receptor.
 *
 * Like the runtime, the search looks at the class of the type, its type arguments,
 * recursively, the bounds of a type variable, and the supertypes of a class which is not
 * a Protobuf message, such as the element type of a class extending `ArrayList<Nothing>`.
 * An array is a class with a type argument in Kotlin, so its component type is a type
 * argument. A type alias is resolved to the type it stands for, in which the parameters
 * of the alias are replaced with the arguments given to it. So an argument that the alias
 * does not use is not searched, as it is not a part of the type at runtime.
 *
 * A search goes to each class and each type variable once, so it ends for types that
 * refer to themselves, such as `Comparable<T>`.
 *
 * @param classes The qualified names of the classes to find.
 */
internal class TypeSearch(private val classes: Set<String>) {

    /**
     * The classes, by their qualified names, and the type variables already visited.
     */
    private val visited = mutableSetOf<Any>()

    /**
     * Tells if the search met a type which is not resolved, such as a class that
     * another processor generates in a later round.
     *
     * A search which finds no class and met such a type is not conclusive.
     */
    var metUnresolved: Boolean = false
        private set

    /**
     * Obtains the first of the [classes] found in the given type, or `null` if there is none.
     */
    fun find(type: KSType): String? = find(type, arguments = emptyMap())

    /**
     * Obtains the first of the [classes] found in the given type, or `null` if there is none.
     *
     * @param type The type to search.
     * @param arguments The searches of the arguments of an enclosing alias, by the names of
     *   the type parameters that the arguments replace. An argument is searched only when
     *   the alias uses the parameter.
     */
    private fun find(type: KSType, arguments: Map<String, () -> String?>): String? {
        if (type.isError) {
            metUnresolved = true
            return null
        }
        return when (val declaration = type.declaration) {
            is KSTypeAlias ->
                find(declaration.type.resolve(), declaration.argumentsOf(type, arguments))
            is KSTypeParameter -> {
                val argument = arguments[declaration.name.asString()]
                if (argument != null) argument() else find(boundsToVisit(declaration))
            }
            is KSClassDeclaration ->
                declaration.fullName?.takeIf { it in classes }
                    ?: find(type.argumentTypes(), arguments)
                    ?: find(supertypesToVisit(declaration))
            else -> null
        }
    }

    /**
     * Obtains the first of the [classes] found in the given types, or `null` if there is none.
     *
     * @param types The types to search.
     * @param arguments The searches of the arguments of an enclosing alias.
     */
    private fun find(
        types: Sequence<KSType>,
        arguments: Map<String, () -> String?> = emptyMap()
    ): String? = types.firstNotNullOfOrNull { find(it, arguments) }

    /**
     * Obtains the searches of the arguments that the given type passes to this alias,
     * by the names of the type parameters of the alias.
     *
     * A star projection passes no type, so it has no search.
     *
     * @param type The type declared via this alias.
     * @param arguments The searches of the arguments of an enclosing alias, which
     *   the arguments of the type may use.
     */
    private fun KSTypeAlias.argumentsOf(
        type: KSType,
        arguments: Map<String, () -> String?>
    ): Map<String, () -> String?> =
        typeParameters.zip(type.arguments)
            .mapNotNull { (parameter, argument) ->
                argument.type?.resolve()?.let { argumentType ->
                    parameter.name.asString() to { find(argumentType, arguments) }
                }
            }
            .toMap()

    /**
     * Obtains the bounds of the given type variable, unless it was visited before.
     */
    private fun boundsToVisit(variable: KSTypeParameter): Sequence<KSType> =
        if (visited.add(variable)) variable.bounds.map { it.resolve() } else emptySequence()

    /**
     * Obtains the supertypes of the given class to look into for the classes of a type.
     *
     * There are none for a Protobuf message, whose supertypes are not the types it holds,
     * and for a class visited before.
     */
    private fun supertypesToVisit(cls: KSClassDeclaration): Sequence<KSType> {
        val name = cls.fullName
        val unseen = name != null && visited.add(name)
        return if (unseen && !cls.isMessage) {
            cls.superTypes.map { it.resolve() }
        } else {
            emptySequence()
        }
    }
}

/**
 * Obtains the types of the arguments of this type, skipping star projections.
 */
private fun KSType.argumentTypes(): Sequence<KSType> =
    arguments.asSequence().mapNotNull { it.type?.resolve() }

/**
 * Tells if this class is a Protobuf message.
 */
private val KSClassDeclaration.isMessage: Boolean
    get() = getAllSuperTypes().any {
        it.declaration.fullName == messageClass
    }
