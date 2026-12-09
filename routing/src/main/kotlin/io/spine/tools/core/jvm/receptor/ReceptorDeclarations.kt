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
import com.google.devtools.ksp.symbol.AnnotationUseSiteTarget
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.KSPropertyAccessor
import com.google.devtools.ksp.symbol.KSPropertyDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.KSTypeAlias
import com.google.devtools.ksp.symbol.KSTypeParameter
import com.google.devtools.ksp.symbol.Modifier
import io.spine.server.model.PropertyAccessor

/**
 * The qualified name of the interface which all Protobuf messages implement.
 */
private const val MESSAGE_CLASS = "com.google.protobuf.Message"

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
    get() {
        val parent = parentDeclaration as? KSClassDeclaration ?: return null
        return if (parent.isCompanionObject && isStatic) {
            parent.parentDeclaration as? KSClassDeclaration
        } else {
            parent
        }
    }

/**
 * Obtains the property of this symbol, if it is a property or an accessor of one,
 * or `null` otherwise.
 *
 * KSP may give an annotation put on an accessor through a use-site target as
 * an annotation of the accessor or of the property, so both lead to the property.
 */
internal val KSAnnotated.property: KSPropertyDeclaration?
    get() = when (this) {
        is KSPropertyAccessor -> receiver
        is KSPropertyDeclaration -> this
        else -> null
    }

/**
 * An accessor of a property, as the source code declares it, with its kind.
 *
 * @property declaration The declaration of the accessor, or `null` if KSP does not
 *   give one.
 * @property kind The kind of the accessor.
 */
internal data class AnnotatedAccessor(
    val declaration: KSPropertyAccessor?,
    val kind: PropertyAccessor
)

/**
 * Obtains the accessors of this property marked with the given annotation.
 *
 * An accessor is marked either directly, or through the `@get:` or `@set:` use-site
 * target of an annotation of the property.
 */
internal fun KSPropertyDeclaration.accessorsWith(
    annotation: Class<out Annotation>
): List<AnnotatedAccessor> = listOfNotNull(
    accessorWith(
        annotation = annotation,
        accessor = getter,
        kind = PropertyAccessor.GETTER,
        target = AnnotationUseSiteTarget.GET
    ),
    accessorWith(
        annotation = annotation,
        accessor = setter,
        kind = PropertyAccessor.SETTER,
        target = AnnotationUseSiteTarget.SET
    )
)

/**
 * Tells if the accessors of this property are compiled to static methods.
 *
 * Such is a property of a companion object annotated with [JvmStatic].
 */
internal val KSPropertyDeclaration.isStatic: Boolean
    get() = hasAnnotation(JvmStatic::class.java)

/**
 * Obtains the class whose methods the accessors of this property are, as the runtime
 * sees them, or `null` if the property is not a member of a class.
 *
 * It is the declaring class, except for a property of a companion object annotated
 * with [JvmStatic]. The accessors of such a property are also compiled to static methods
 * of the enclosing class, with the same annotations.
 */
internal val KSPropertyDeclaration.modelClass: KSClassDeclaration?
    get() {
        val parent = parentDeclaration as? KSClassDeclaration ?: return null
        return if (parent.isCompanionObject && isStatic) {
            parent.parentDeclaration as? KSClassDeclaration
        } else {
            parent
        }
    }

/**
 * Obtains the name the Kotlin compiler gives by default to the method
 * of the given accessor of this property.
 */
internal fun KSPropertyDeclaration.defaultJvmName(kind: PropertyAccessor): String {
    val name = simpleName.asString()
    val prefix = when (kind) {
        PropertyAccessor.GETTER -> "get"
        PropertyAccessor.SETTER -> "set"
    }
    return prefix + name.replaceFirstChar { it.uppercaseChar() }
}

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
 * Obtains the given accessor of this property if it is marked with the given annotation,
 * or `null` otherwise.
 */
private fun KSPropertyDeclaration.accessorWith(
    annotation: Class<out Annotation>,
    accessor: KSPropertyAccessor?,
    kind: PropertyAccessor,
    target: AnnotationUseSiteTarget
): AnnotatedAccessor? {
    val marked = accessor?.hasAnnotation(annotation) == true ||
            annotations.any { it.useSiteTarget == target && it.isOf(annotation) }
    return if (marked) AnnotatedAccessor(accessor, kind) else null
}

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
