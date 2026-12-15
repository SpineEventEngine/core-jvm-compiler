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

import com.google.devtools.ksp.findActualType
import com.google.devtools.ksp.getAllSuperTypes
import com.google.devtools.ksp.isAbstract
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSAnnotation
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSDeclaration
import com.google.devtools.ksp.symbol.KSTypeAlias
import com.google.devtools.ksp.symbol.Modifier
import com.google.devtools.ksp.symbol.Origin

/**
 * Obtains the declaration of the class with the given qualified name,
 * or `null` if the class is not in the compilation.
 */
internal fun Resolver.classByName(name: String): KSClassDeclaration? =
    getClassDeclarationByName(getKSNameFromString(name))

/**
 * Obtains the concrete classes declared in the files new in the current round,
 * nested classes included.
 *
 * A concrete class is a class that is neither abstract nor a sealed class of Kotlin,
 * or an object.
 */
internal fun Resolver.newConcreteClasses(): Sequence<KSClassDeclaration> =
    getNewFiles()
        .flatMap { it.declarations.classes() }
        .filter { it.isConcrete }

/**
 * Obtains the classes among these declarations and, recursively,
 * the classes nested in them.
 */
private fun Sequence<KSDeclaration>.classes(): Sequence<KSClassDeclaration> =
    filterIsInstance<KSClassDeclaration>()
        .flatMap { sequenceOf(it) + it.declarations.classes() }

/**
 * The qualified name of this declaration, or `null` if there is none,
 * as for a local class.
 */
internal val KSDeclaration.fullName: String?
    get() = qualifiedName?.asString()

/**
 * Obtains the binary name of this class, which [Class.forName] takes,
 * or `null` if the class has no qualified name.
 *
 * Unlike the qualified name, the binary name separates a nested class
 * from its enclosing class with `$`.
 */
internal val KSClassDeclaration.binaryName: String?
    get() {
        val qualified = fullName ?: return null
        val pkg = packageName.asString()
        val prefix = if (pkg.isEmpty()) "" else "$pkg."
        return prefix + qualified.removePrefix(prefix).replace('.', '$')
    }

/**
 * Tells if an instance of this class may be created, so that the runtime may
 * build the model of the class.
 *
 * A sealed class of Kotlin is abstract, while a sealed class of Java is abstract
 * only if it is declared so.
 */
internal val KSClassDeclaration.isConcrete: Boolean
    get() = classKind == ClassKind.OBJECT ||
            (classKind == ClassKind.CLASS && !isAbstract() && !isKotlinSealed)

/**
 * Tells if this class is a sealed class of Kotlin.
 */
private val KSClassDeclaration.isKotlinSealed: Boolean
    get() = Modifier.SEALED in modifiers && origin != Origin.JAVA && origin != Origin.JAVA_LIB

/**
 * Tells if this declaration comes from the sources of the compiled module, rather than
 * from a library.
 *
 * The origin tells this for all the declarations, while
 * [containingFile][KSDeclaration.containingFile] does not: it is `null` for a declaration
 * of a Kotlin library, but for a declaration of a Java library it is the class file.
 */
internal val KSDeclaration.isInSources: Boolean
    get() = origin == Origin.KOTLIN || origin == Origin.JAVA

/**
 * Tells if all the supertypes of this class are resolved.
 *
 * A supertype is not resolved, for example, when another processor generates it
 * in a later round.
 */
internal fun KSClassDeclaration.hasResolvedSupertypes(): Boolean =
    getAllSuperTypes().none { it.isError }

/**
 * Obtains the superclasses of this class, from the closest one to the most distant.
 *
 * The interfaces implemented by the classes are not included.
 */
internal fun KSClassDeclaration.superclasses(): Sequence<KSClassDeclaration> =
    generateSequence(superclass()) { it.superclass() }

/**
 * Obtains the direct superclass of this class, or `null` if there is none.
 */
private fun KSClassDeclaration.superclass(): KSClassDeclaration? =
    directSupertypes().firstOrNull { it.classKind == ClassKind.CLASS }

/**
 * Obtains the interfaces implemented by these classes, directly or through
 * superinterfaces.
 *
 * Each interface is returned once, even if several classes implement it.
 */
internal fun Iterable<KSClassDeclaration>.interfaces(): List<KSClassDeclaration> {
    val found = mutableListOf<KSClassDeclaration>()
    val names = mutableSetOf<String>()
    var level = flatMap { it.directInterfaces() }
    while (level.isNotEmpty()) {
        val unseen = level.filter { type ->
            val name = type.fullName
            name == null || names.add(name)
        }
        found += unseen
        level = unseen.flatMap { it.directInterfaces() }
    }
    return found
}

/**
 * Obtains the interfaces that this class or interface directly extends or implements.
 */
private fun KSClassDeclaration.directInterfaces(): Sequence<KSClassDeclaration> =
    directSupertypes().filter { it.classKind == ClassKind.INTERFACE }

/**
 * Obtains the classes and interfaces that this class or interface directly
 * extends or implements.
 *
 * A supertype referenced via a type alias is resolved to the aliased class.
 */
private fun KSClassDeclaration.directSupertypes(): Sequence<KSClassDeclaration> =
    superTypes.mapNotNull { it.resolve().declaration.actualClass() }

/**
 * Obtains the class declared by this declaration, resolving a type alias
 * to the class it stands for, or `null` if this is not a class.
 */
internal fun KSDeclaration.actualClass(): KSClassDeclaration? =
    when (this) {
        is KSTypeAlias -> findActualType()
        else -> this as? KSClassDeclaration
    }

/**
 * Tells if this symbol is annotated with the given annotation class.
 */
internal fun KSAnnotated.hasAnnotation(annotation: Class<out Annotation>): Boolean =
    annotations.any { it.isOf(annotation) }

/**
 * Tells if this annotation is of the given annotation class.
 *
 * The type of the annotation is always resolved, since the short name of
 * an annotation is the name used in the code, which may be an import alias.
 * An annotation used via a type alias is resolved to the aliased class.
 */
internal fun KSAnnotation.isOf(annotation: Class<out Annotation>): Boolean =
    annotationType.resolve().declaration.actualClass()?.fullName ==
            annotation.canonicalName
