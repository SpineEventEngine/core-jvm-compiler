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

package io.spine.tools.core.jvm.ksp.processor

import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.symbol.ClassKind.INTERFACE
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.KSTypeArgument
import com.google.devtools.ksp.symbol.Variance

/**
 * Tells if this type represents an interface.
 */
public val KSType.isInterface: Boolean
    get() = (declaration is KSClassDeclaration)
            && (declaration as KSClassDeclaration).classKind == INTERFACE

/**
 * Obtains a simple name of the type surrounded with back ticks.
 */
public val KSType.ref: String
    get() = "`${declaration.simpleName.asString()}`"

/**
 * Obtains a qualified name of the type surrounded with back ticks.
 */
public val KSType.qualifiedRef: String
    get() = "`${declaration.qualifiedName?.asString()}`"

/**
 * Transforms this instance of [KSType] to an instance of [KSTypeArgument]
 * using the given [resolver].
 *
 * @param resolver The resolver to create the type argument instance.
 * @param variance The variance to use for the type argument.
 *  The default value is [Variance.INVARIANT].
 */
public fun KSType.toTypeArgument(
    resolver: Resolver,
    variance: Variance = Variance.INVARIANT
): KSTypeArgument {
    val typeRef = resolver.createKSTypeReferenceFromKSType(this)
    return resolver.getTypeArgument(typeRef, variance)
}
