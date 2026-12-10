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
 * Gives the names of types and methods as Java reflection prints them.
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
    @OptIn(KspExperimental::class)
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
    fun typeName(type: KSType): String {
        val name = type.declaration.qualifiedName?.asString()
        val primitive = primitives[name]?.takeIf { type.nullability == Nullability.NOT_NULL }
        val primitiveElement = primitiveArrays[name]
        return when {
            primitive != null -> primitive
            primitiveElement != null -> "$primitiveElement[]"
            name == ARRAY -> elementName(type) + "[]"
            else -> className(type)
        }
    }

    /**
     * Obtains the text for the method with the given signature, as
     * [Method.toString][java.lang.reflect.Method.toString] gives it.
     *
     * For example: `protected final void com.acme.TaskView.on(com.acme.TaskAdded)`.
     *
     * The continuation which the method of a suspending function takes is not handled.
     */
    fun methodText(signature: JvmSignature): String {
        val result = if (signature.isVoid) "void" else typeName(signature.result)
        val owner = signature.owner.binaryName ?: signature.owner.simpleName.asString()
        val parameters = signature.parameters.joinToString(",") { typeName(it) }
        val exceptions = signature.exceptions.joinToString(",") { className(it) }
        val throws = if (exceptions.isEmpty()) "" else " throws $exceptions"
        val method = "$result $owner.${signature.name}($parameters)$throws"
        return (signature.function.javaModifiers + method).joinToString(" ")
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
            element == null -> OBJECT
            name == ARRAY || name in primitiveArrays -> typeName(element)
            else -> className(element)
        }
    }

    private companion object {

        const val ARRAY = "kotlin.Array"
        const val OBJECT = "java.lang.Object"

        /**
         * The simple names of the primitive Kotlin types.
         */
        val primitiveNames = listOf(
            "Boolean", "Byte", "Char", "Short", "Int", "Long", "Float", "Double"
        )

        /**
         * Maps the names of the primitive Kotlin types to the primitive Java types.
         */
        val primitives: Map<String, String> =
            primitiveNames.associate { "kotlin.$it" to it.lowercase() }

        /**
         * Maps the names of the Kotlin arrays of primitives to the primitive Java types
         * of their elements.
         */
        val primitiveArrays: Map<String, String> =
            primitiveNames.associate { "kotlin.${it}Array" to it.lowercase() }
    }
}
