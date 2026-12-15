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

import com.google.devtools.ksp.symbol.KSPropertyAccessor
import io.spine.server.model.MethodNoun
import io.spine.server.model.receptorAnnotationOnAccessor
import io.spine.server.model.receptorAnnotationOnStatic
import io.spine.server.model.severalReceptorAnnotations
import io.spine.server.model.unsupportedReceptorAnnotation
import io.spine.string.Diags.backtick

/**
 * Describes the given accessor of a property marked with several receptor annotations.
 *
 * The runtime sees the accessor as a method, so the [description][severalReceptorAnnotations]
 * refers to the method of the accessor.
 *
 * @param accessor The accessor marked with the annotations.
 * @param jvmName The name of the method of the accessor.
 */
internal fun severalAnnotationsError(accessor: AccessorMethod, jvmName: String): String {
    val annotations = accessor.declaration.receptorAnnotations
    val problem = severalReceptorAnnotations(
        method = accessor.reference(jvmName),
        annotations = annotations,
        noun = MethodNoun.KOTLIN
    )
    return "$problem ${seeDocumentation(annotations)}"
}

/**
 * Describes the given accessor of a property, marked with a receptor annotation
 * that this base class does not support.
 *
 * The runtime sees the accessor as a method, so the [description][unsupportedReceptorAnnotation]
 * refers to the method of the accessor, such as `` `com.acme.TaskProcess.setStatus(Status)` ``.
 *
 * @param accessor The accessor marked with the annotation.
 * @param jvmName The name of the method of the accessor.
 * @param annotation The receptor annotation of the accessor.
 */
internal fun BaseClass.unsupportedAccessorError(
    accessor: AccessorMethod,
    jvmName: String,
    annotation: Class<out Annotation>
): String {
    val problem = unsupportedReceptorAnnotation(
        baseClass = cls,
        method = accessor.reference(jvmName),
        annotation = annotation,
        noun = MethodNoun.KOTLIN
    )
    return "$problem ${seeDocumentation(listOf(annotation))}"
}

/**
 * Describes the given accessor of a property compiled to a static method, marked
 * with a receptor annotation.
 *
 * The runtime sees the accessor as a static method, so
 * the [description][receptorAnnotationOnStatic] refers to that method. For a property
 * of a companion object, it is a method of the enclosing class.
 *
 * @param accessor The accessor marked with the annotation.
 * @param jvmName The name of the method of the accessor.
 * @param annotation The receptor annotation of the accessor.
 */
internal fun staticAccessorError(
    accessor: AccessorMethod,
    jvmName: String,
    annotation: Class<out Annotation>
): String {
    val problem = receptorAnnotationOnStatic(
        method = accessor.reference(jvmName),
        annotation = annotation,
        noun = MethodNoun.KOTLIN
    )
    return "$problem ${seeDocumentation(listOf(annotation))}"
}

/**
 * Describes the given accessor of a property marked with a receptor annotation.
 *
 * The text does not depend on the class that declares the property.
 *
 * @param accessor The accessor marked with the annotation.
 * @param annotation The receptor annotation of the accessor.
 */
internal fun accessorReceptorError(
    accessor: KSPropertyAccessor,
    annotation: Class<out Annotation>
): String {
    val problem = receptorAnnotationOnAccessor(
        property = accessor.receiver.reference,
        annotation = annotation,
        accessor = accessor.kind
    )
    return "$problem ${seeDocumentation(listOf(annotation))}"
}

/**
 * Obtains the sentence which refers to the documentation of the given receptor annotations.
 *
 * The errors about accessors end with it, in place of the sentence about the runtime
 * failure. A receptor annotation on an accessor is always an error, whether or not
 * the runtime rejects it.
 */
private fun seeDocumentation(annotations: List<Class<out Annotation>>): String {
    val names = annotations.joinToString(separator = " and ") { backtick("@${it.simpleName}") }
    return "See the documentation of $names for details."
}
