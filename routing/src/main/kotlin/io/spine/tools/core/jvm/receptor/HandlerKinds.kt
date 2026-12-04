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
 * The [handler kinds][HandlerKind] whose base classes are in the classpath
 * of a compilation.
 *
 * @property baseTypes The star-projected types of the base classes of the kinds.
 */
internal class HandlerKinds private constructor(
    private val baseTypes: Map<HandlerKind, KSType>
) {

    /**
     * Obtains the kind of the given class, or `null` if the class is not a handler.
     *
     * No base class of a kind derives from the base class of another,
     * so at most one kind matches.
     */
    fun of(cls: KSClassDeclaration): HandlerKind? {
        val type = cls.asStarProjectedType()
        return baseTypes.entries
            .firstOrNull { (_, baseType) -> baseType.isAssignableFrom(type) }
            ?.key
    }

    companion object {

        /**
         * Resolves the base classes of the handler kinds in the compilation
         * of the given [resolver].
         *
         * @return the resolved kinds, or `null` if the base class of none of
         *  the kinds is in the compilation classpath.
         */
        fun resolve(resolver: Resolver): HandlerKinds? {
            val baseTypes = HandlerKind.entries
                .mapNotNull { kind ->
                    resolver.classByName(kind.baseClass.canonicalName)
                        ?.let { kind to it.asStarProjectedType() }
                }
                .toMap()
            return baseTypes.takeIf { it.isNotEmpty() }?.let(::HandlerKinds)
        }
    }
}
