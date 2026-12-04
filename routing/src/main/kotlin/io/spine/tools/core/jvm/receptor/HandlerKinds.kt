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

import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSType
import io.spine.server.model.HandlerKind

/**
 * The [handler kinds][HandlerKind.all] whose base classes are in the classpath
 * of a compilation.
 *
 * @property baseTypes The kinds paired with the star-projected types of their base classes.
 */
internal class HandlerKinds private constructor(
    private val baseTypes: List<Pair<HandlerKind, KSType>>
) {

    /**
     * Obtains the kind of the given class, or `null` if the class is not a handler.
     *
     * No base class of a kind derives from the base class of another,
     * so at most one kind matches.
     */
    fun of(cls: KSClassDeclaration): HandlerKind? {
        val type = cls.asStarProjectedType()
        return baseTypes
            .firstOrNull { (_, baseType) -> baseType.isAssignableFrom(type) }
            ?.first
    }

    companion object {

        /**
         * Resolves the base classes of the handler kinds in the compilation
         * of the given [resolver].
         *
         * @return the resolved kinds, or `null` if the compilation classpath has
         *  no base class of any kind.
         */
        fun resolve(resolver: Resolver): HandlerKinds? {
            val baseTypes = HandlerKind.all.mapNotNull { kind ->
                resolver.classByName(kind.baseClassName)
                    ?.let { kind to it.asStarProjectedType() }
            }
            return baseTypes.takeIf { it.isNotEmpty() }?.let(::HandlerKinds)
        }
    }
}

/**
 * The qualified name of the base class of this kind.
 */
internal val HandlerKind.baseClassName: String
    get() = baseClass.java.canonicalName

/**
 * The classes of the annotations of the receptors that the classes of this kind call.
 */
internal val HandlerKind.receptorClasses: List<Class<out Annotation>>
    get() = receptors.map { it.java }

/**
 * Tells if the classes of this kind call the functions marked with the given annotation.
 */
internal fun HandlerKind.reads(annotation: Class<out Annotation>): Boolean =
    receptors.any { it.java == annotation }
