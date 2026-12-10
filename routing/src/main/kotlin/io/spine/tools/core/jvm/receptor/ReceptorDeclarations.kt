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
import com.google.devtools.ksp.symbol.Modifier
import com.google.devtools.ksp.symbol.Origin
import io.spine.server.model.PropertyAccessor
import io.spine.server.model.Receptors

/**
 * The qualified name of the interface which all Protobuf messages implement.
 */
private const val MESSAGE_CLASS = "com.google.protobuf.Message"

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
 * Obtains the class whose model the runtime builds with the method of this function,
 * or `null` if the function is not a member of a class.
 *
 * It is the declaring class, except for a function of a companion object annotated
 * with [JvmStatic]. Such a function is also compiled to a static method of
 * the enclosing class, with the same annotations, so the runtime sees it there.
 */
internal val KSFunctionDeclaration.modelClass: KSClassDeclaration?
    get() = classOfMethod(isStatic)

/**
 * Obtains the functions compiled to the methods of this class or interface.
 *
 * These are the functions it declares, and the functions of its companion object annotated
 * with [JvmStatic], which are also compiled to static methods of this class.
 */
internal fun KSClassDeclaration.methodFunctions(): Sequence<KSFunctionDeclaration> {
    val companionFunctions = declarations
        .filterIsInstance<KSClassDeclaration>()
        .filter { it.isCompanionObject }
        .flatMap { it.getDeclaredFunctions() }
        .filter { it.isStatic }
    return getDeclaredFunctions() + companionFunctions
}

/**
 * Obtains the class to which the method compiled from this member belongs,
 * or `null` if this declaration is not a member of a class.
 *
 * @param isStatic Tells if the method is static. A static method compiled from a member
 *   of a companion object belongs to the enclosing class.
 */
private fun KSDeclaration.classOfMethod(isStatic: Boolean): KSClassDeclaration? {
    val parent = parentDeclaration as? KSClassDeclaration
    val owner = if (isStatic && parent?.isCompanionObject == true) {
        parent.parentDeclaration
    } else {
        parent
    }
    return owner as? KSClassDeclaration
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
 * An accessor of a Kotlin property, seen as the method to which it is compiled.
 *
 * @property declaration The declaration of the accessor. KSP gives one for a default
 *   accessor too.
 */
internal class AccessorMethod(val declaration: KSPropertyAccessor) {

    /**
     * The property of the accessor.
     */
    val property: KSPropertyDeclaration = declaration.receiver

    /**
     * The kind of the accessor.
     */
    val kind: PropertyAccessor =
        if (declaration is KSPropertyGetter) PropertyAccessor.GETTER else PropertyAccessor.SETTER

    /**
     * Tells if the Kotlin compiler generates a method for the accessor.
     *
     * It generates none for a default accessor of a private property, unless the property
     * is delegated, and drops the annotations of such an accessor. So the runtime does not
     * see them.
     *
     * KSP does not tell if an accessor present in the code has a body. So an accessor
     * declared as `private set` is taken for one with a method.
     */
    val isGenerated: Boolean
        get() = declaration.origin != Origin.SYNTHETIC ||
                property.isDelegated() ||
                Modifier.PRIVATE !in property.modifiers

    /**
     * Tells if the accessor is compiled to a static method.
     *
     * [JvmStatic] put on the property applies to both its accessors, while the one put
     * on an accessor, directly or through the `@get:` or `@set:` use-site target, applies
     * to this accessor only. KSP gives an annotation with such a target as an annotation
     * of the accessor, and not of the property.
     */
    val isStatic: Boolean
        get() = declaration.hasAnnotation(JvmStatic::class.java) ||
                property.hasAnnotation(JvmStatic::class.java)

    /**
     * The class whose model the runtime builds with the method of the accessor,
     * or `null` if the property is not a member of a class.
     *
     * It is the declaring class, except for a [static][isStatic] accessor of a property
     * of a companion object. Such an accessor is also compiled to a static method of
     * the enclosing class, with the same annotations, so the runtime sees it there.
     */
    val modelClass: KSClassDeclaration?
        get() = property.classOfMethod(isStatic)
}

/**
 * The accessors of this property.
 */
internal val KSPropertyDeclaration.accessors: List<AccessorMethod>
    get() = listOfNotNull(getter, setter).map { AccessorMethod(it) }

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
    get() = qualifiedName?.asString()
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
 * argument. A type alias is resolved to the type it stands for.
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
    fun find(type: KSType): String? {
        if (type.isError) {
            metUnresolved = true
            return null
        }
        return when (val declaration = type.declaration) {
            is KSTypeAlias -> find(sequenceOf(declaration.type.resolve()) + type.argumentTypes())
            is KSTypeParameter -> find(boundsToVisit(declaration))
            is KSClassDeclaration ->
                declaration.qualifiedName?.asString()?.takeIf { it in classes }
                    ?: find(type.argumentTypes())
                    ?: find(supertypesToVisit(declaration))
            else -> null
        }
    }

    /**
     * Obtains the first of the [classes] found in the given types, or `null` if there is none.
     */
    private fun find(types: Sequence<KSType>): String? =
        types.firstNotNullOfOrNull { find(it) }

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
        val name = cls.qualifiedName?.asString()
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
        it.declaration.qualifiedName?.asString() == MESSAGE_CLASS
    }
