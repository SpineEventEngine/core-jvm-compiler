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
import com.google.devtools.ksp.symbol.KSPropertyAccessor

/**
 * Tells if the runtime sees this accessor as a method with a receptor annotation.
 */
internal val AccessorMethod.isMarkedAsReceptor: Boolean
    get() = isGenerated && declaration.receptorAnnotations.isNotEmpty()

/**
 * Describes the problems with this accessor, declared in the sources and marked with
 * receptor annotations.
 *
 * A receptor annotation on an accessor is always a misuse, whatever the visibility of
 * the property is, whether the accessor has a method, and whether the property belongs to
 * a handler class. So there is always a problem.
 *
 * There is a problem for each [method][methods] of the accessor in a handler class, as
 * the runtime sees it. If there are no such methods, there is one problem, which is that
 * accessors cannot be receptors.
 *
 * @param resolver The resolver of the current round, which gives the names of the methods.
 */
internal fun KSPropertyAccessor.misplacements(resolver: Resolver): List<String> =
    methods.mapNotNull { method ->
        BaseClass.of(method.owner.cls)?.let { base -> method.misplacement(base, resolver) }
    }.ifEmpty {
        listOf(accessorReceptorError(accessor = this, annotation = receptorAnnotations.first()))
    }

/**
 * Describes the first problem with this accessor, marked with receptor annotations,
 * in a class deriving from the given [base] class.
 *
 * There is always a problem, since an accessor cannot be a receptor.
 *
 * @param base The base class of the handler class.
 * @param resolver The resolver of the current round, which gives the name of the method.
 */
internal fun AccessorMethod.misplacement(base: BaseClass, resolver: Resolver): String {
    val annotations = declaration.receptorAnnotations
    val annotation = annotations.first()
    return when {
        annotations.size > 1 -> severalAnnotationsError(this, jvmName(resolver))
        !base.supports(annotation) -> base.unsupportedAccessorError(
            accessor = this,
            jvmName = jvmName(resolver),
            annotation = annotation
        )
        owner.isStatic -> staticAccessorError(
            accessor = this,
            jvmName = jvmName(resolver),
            annotation = annotation
        )
        else -> accessorReceptorError(declaration, annotation)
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
