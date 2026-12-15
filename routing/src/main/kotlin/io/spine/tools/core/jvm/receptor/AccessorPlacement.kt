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

/**
 * Tells if the runtime sees this accessor as a method with a receptor annotation.
 */
internal val AccessorMethod.isMarkedAsReceptor: Boolean
    get() = isGenerated && declaration.receptorAnnotations.isNotEmpty()

/**
 * Tells if this accessor is to be reported for its receptor annotations, given that
 * it is declared in the sources.
 *
 * It is so for an accessor [seen by the runtime][isMarkedAsReceptor], and for an annotated
 * accessor of a property compiled to a field with [JvmField]. The latter has no method,
 * so the runtime accepts its class, but the annotation has no effect, and the receptor that
 * the developer meant is never called.
 */
internal val AccessorMethod.isReportedInSources: Boolean
    get() = isMarkedAsReceptor ||
            (property.isJvmField && declaration.receptorAnnotations.isNotEmpty())

/**
 * Describes the first problem with this accessor, marked with receptor annotations,
 * in a class deriving from the given [base] class.
 *
 * There is always a problem, since an accessor cannot be a receptor.
 *
 * @param base The base class of the handler class.
 * @param resolver The resolver of the current round, which gives the name of the method.
 * @param handlerClass The handler class that would fail, or `null` to name no class.
 */
internal fun AccessorMethod.misplacement(
    base: BaseClass,
    resolver: Resolver,
    handlerClass: KSClassDeclaration? = null
): String {
    val annotations = declaration.receptorAnnotations
    val annotation = annotations.first()
    return when {
        annotations.size > 1 -> base.severalAnnotationsError(
            accessor = this,
            jvmName = jvmName(resolver),
            handlerClass = handlerClass
        )
        !base.supports(annotation) -> base.unsupportedAccessorError(
            accessor = this,
            jvmName = jvmName(resolver),
            annotation = annotation,
            handlerClass = handlerClass
        )
        owner.isStatic -> base.staticAccessorError(
            accessor = this,
            jvmName = jvmName(resolver),
            annotation = annotation,
            handlerClass = handlerClass
        )
        else -> base.accessorReceptorError(
            accessor = this,
            annotation = annotation,
            handlerClass = handlerClass
        )
    }
}

/**
 * Obtains the name of the method of this accessor.
 *
 * The name comes from [Resolver.getJvmName], which KSP marks as experimental. It applies
 * the rules of the Kotlin compiler, such as the names of the accessors of an `is`-prefixed
 * property and [JvmName], which would otherwise have to be repeated here. For a property
 * of a library, it also gives the suffix of an `internal` accessor with the name of
 * the module of the library.
 */
@OptIn(KspExperimental::class) // For `Resolver.getJvmName`.
private fun AccessorMethod.jvmName(resolver: Resolver): String =
    resolver.getJvmName(declaration) ?: kind.defaultJvmName(property.simpleName.asString())
