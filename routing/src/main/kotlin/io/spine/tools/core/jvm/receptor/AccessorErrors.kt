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

import com.google.devtools.ksp.symbol.KSClassDeclaration
import io.spine.server.model.MethodNoun
import io.spine.server.model.receptorAnnotationOnAccessor
import io.spine.server.model.receptorAnnotationOnStatic
import io.spine.server.model.severalReceptorAnnotations
import io.spine.server.model.unsupportedReceptorAnnotation

/**
 * The word for a property in the sentence about the runtime failure.
 */
private const val PROPERTY = "property"

/**
 * Describes the given accessor of a property marked with several receptor annotations,
 * and the runtime failure it leads to.
 *
 * The runtime sees the accessor as a method, so the [description][severalReceptorAnnotations]
 * refers to the method of the accessor.
 *
 * @param accessor The accessor marked with the annotations.
 * @param jvmName The name of the method of the accessor.
 * @param handlerClass The handler class that would fail, or `null` to name no class.
 */
internal fun BaseClass.severalAnnotationsError(
    accessor: AccessorMethod,
    jvmName: String,
    handlerClass: KSClassDeclaration?
): String {
    val problem = severalReceptorAnnotations(
        method = accessor.reference(jvmName),
        annotations = accessor.declaration.receptorAnnotations,
        noun = MethodNoun.KOTLIN
    )
    return problem + accessorFailure(accessor, handlerClass)
}

/**
 * Describes the given accessor of a property, marked with a receptor annotation
 * that this base class does not support, and the runtime failure it leads to.
 *
 * The runtime sees the accessor as a method, so the [description][unsupportedReceptorAnnotation]
 * refers to the method of the accessor, such as `` `com.acme.TaskProcess.setStatus(Status)` ``.
 *
 * @param accessor The accessor marked with the annotation.
 * @param jvmName The name of the method of the accessor.
 * @param annotation The receptor annotation of the accessor.
 * @param handlerClass The handler class that would fail, or `null` to name no class.
 */
internal fun BaseClass.unsupportedAccessorError(
    accessor: AccessorMethod,
    jvmName: String,
    annotation: Class<out Annotation>,
    handlerClass: KSClassDeclaration?
): String {
    val problem = unsupportedReceptorAnnotation(
        baseClass = cls,
        method = accessor.reference(jvmName),
        annotation = annotation,
        noun = MethodNoun.KOTLIN
    )
    return problem + accessorFailure(accessor, handlerClass)
}

/**
 * Describes the given accessor of a property compiled to a static method, marked
 * with a receptor annotation, and the runtime failure it leads to.
 *
 * The runtime sees the accessor as a static method, so
 * the [description][receptorAnnotationOnStatic] refers to that method. For a property
 * of a companion object, it is a method of the enclosing class.
 *
 * @param accessor The accessor marked with the annotation.
 * @param jvmName The name of the method of the accessor.
 * @param annotation The receptor annotation of the accessor.
 * @param handlerClass The handler class that would fail, or `null` to name no class.
 */
internal fun BaseClass.staticAccessorError(
    accessor: AccessorMethod,
    jvmName: String,
    annotation: Class<out Annotation>,
    handlerClass: KSClassDeclaration?
): String {
    val problem = receptorAnnotationOnStatic(
        method = accessor.reference(jvmName),
        annotation = annotation,
        noun = MethodNoun.KOTLIN
    )
    return problem + accessorFailure(accessor, handlerClass)
}

/**
 * Describes the given accessor of a property marked with a receptor annotation,
 * and the runtime failure it leads to.
 *
 * @param accessor The accessor marked with the annotation.
 * @param annotation The receptor annotation of the accessor.
 * @param handlerClass The handler class that would fail, or `null` to name no class.
 */
internal fun BaseClass.accessorReceptorError(
    accessor: AccessorMethod,
    annotation: Class<out Annotation>,
    handlerClass: KSClassDeclaration?
): String {
    val problem = receptorAnnotationOnAccessor(
        property = accessor.property.reference,
        annotation = annotation,
        accessor = accessor.kind
    )
    return problem + accessorFailure(accessor, handlerClass)
}

/**
 * Obtains a space and the sentence about the runtime failure that the given accessor marked
 * with a receptor annotation leads to, or an empty string if the accessor
 * [has no method][AccessorMethod.isGenerated].
 *
 * The runtime does not see an accessor without a method, so there is no failure.
 *
 * @param accessor The accessor marked with the annotation.
 * @param handlerClass The handler class that would fail, or `null` to name no class.
 */
private fun BaseClass.accessorFailure(
    accessor: AccessorMethod,
    handlerClass: KSClassDeclaration?
): String =
    if (accessor.isGenerated) {
        " " + runtimeFailure(subject = PROPERTY, handlerClass = handlerClass)
    } else {
        ""
    }
