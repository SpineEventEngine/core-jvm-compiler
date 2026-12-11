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
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.Nullability

/**
 * Gives the names of types and the references to methods as the runtime prints them.
 *
 * @param resolver The resolver of the current round.
 * @param types Gives the erasure of types.
 */
internal class JavaNames(
    private val resolver: Resolver,
    private val types: JvmTypes
) {

    /**
     * Obtains the name of the Java class of the given type, as [Class.getName] gives it.
     *
     * KSP gives some Java classes, such as [Throwable], as Kotlin classes.
     * [Resolver.mapKotlinNameToJava] maps their names back. It is experimental, but it spares
     * repeating the mapping of the Kotlin compiler here.
     */
    @OptIn(KspExperimental::class) // For `Resolver.mapKotlinNameToJava`.
    fun className(type: KSType): String {
        val mapped = type.declaration.qualifiedName?.let(resolver::mapKotlinNameToJava)
        return mapped?.asString()
            ?: (type.declaration as? KSClassDeclaration)?.binaryName
            ?: type.declaration.simpleName.asString()
    }

    /**
     * Obtains the name of the given erased type, as [Class.getTypeName] gives it.
     *
     * A non-null primitive Kotlin type is a primitive Java type. A nullable one, or one
     * whose nullability Java does not tell, is named by its boxed class. An array is named
     * by the type of its elements followed by brackets.
     */
    private fun typeName(type: KSType): String {
        val name = type.declaration.qualifiedName?.asString()
        val primitive = primitives[name]?.takeIf { type.nullability == Nullability.NOT_NULL }
        val primitiveElement = primitiveArrays[name]
        return when {
            primitive != null -> primitive
            primitiveElement != null -> "$primitiveElement[]"
            name == arrayClass -> elementName(type) + "[]"
            else -> className(type)
        }
    }

    /**
     * Obtains the reference to the method with the given signature, as the runtime gives it
     * in diagnostic messages.
     *
     * The reference gives the binary name of the class, the name of the method without
     * the suffix of an `internal` function, and the simple names of the parameter types.
     * For example: `com.acme.TaskView.on(TaskAdded)`.
     */
    fun reference(signature: JvmSignature): String {
        val owner = signature.owner.binaryName ?: signature.owner.simpleName.asString()
        val parameters = signature.parameters.joinToString { simpleName(it) }
        return "$owner.${unmangled(signature)}($parameters)"
    }

    /**
     * Obtains the simple name of the given erased type, as [Class.getSimpleName] gives it.
     */
    private fun simpleName(type: KSType): String =
        typeName(type).substringAfterLast('.').substringAfterLast('$')

    /**
     * Obtains the name of the method of the given signature without the suffix that
     * the Kotlin compiler adds to the name of an `internal` function.
     */
    private fun unmangled(signature: JvmSignature): String {
        val source = signature.function.simpleName.asString()
        return if (signature.name.startsWith("$source$")) source else signature.name
    }

    /**
     * Obtains the name of the type of the elements of the given array.
     *
     * The elements of [Array] are objects, so a primitive type is named by its boxed class.
     */
    private fun elementName(array: KSType): String {
        val element = array.arguments.singleOrNull()?.type?.resolve()?.let(types::erase)
        val name = element?.declaration?.qualifiedName?.asString()
        return when {
            element == null -> objectClass
            name == arrayClass || name in primitiveArrays -> typeName(element)
            else -> className(element)
        }
    }

    private companion object {

        /**
         * The qualified name of the Kotlin class of arrays.
         */
        private val arrayClass: String = checkNotNull(Array<Any>::class.qualifiedName)

        /**
         * The qualified name of the Java class from which all the classes derive.
         */
        private val objectClass: String = Any::class.java.canonicalName

        /**
         * The simple names of the primitive Kotlin types.
         */
        private val primitiveNames = listOf(
            "Boolean", "Byte", "Char", "Short", "Int", "Long", "Float", "Double"
        )

        /**
         * Maps the names of the primitive Kotlin types to the primitive Java types.
         */
        private val primitives: Map<String, String> =
            primitiveNames.associate { "kotlin.$it" to it.lowercase() }

        /**
         * Maps the names of the Kotlin arrays of primitives to the primitive Java types
         * of their elements.
         */
        private val primitiveArrays: Map<String, String> =
            primitiveNames.associate { "kotlin.${it}Array" to it.lowercase() }
    }
}
