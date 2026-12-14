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

import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import io.spine.server.model.AbstractTypeKind
import io.spine.server.model.MisplacedReceptorAnnotationError
import io.spine.server.model.receptorAnnotationInAbstractType
import io.spine.tools.core.jvm.ksp.processor.diagRef

/**
 * Tells if the class file of this class is abstract: if it is an interface, or a class
 * that is abstract or sealed in Kotlin.
 *
 * The runtime rejects the receptors declared in such a type. See [AbstractTypeKind].
 */
internal val KSClassDeclaration.isAbstractType: Boolean
    get() = classKind == ClassKind.INTERFACE || (classKind == ClassKind.CLASS && !isConcrete)

/**
 * Obtains the kind of this type for the texts of the runtime, if it is
 * [abstract][isAbstractType].
 */
internal val KSClassDeclaration.abstractTypeKind: AbstractTypeKind
    get() = if (classKind == ClassKind.INTERFACE) {
        AbstractTypeKind.INTERFACE
    } else {
        AbstractTypeKind.ABSTRACT_CLASS
    }

/**
 * Describes the given function that an abstract class or an interface declares with
 * a receptor annotation that this base class supports, and the runtime failure it leads to.
 *
 * The [description][receptorAnnotationInAbstractType] of the problem is followed by
 * the sentence saying that the handler class would fail at runtime with
 * [MisplacedReceptorAnnotationError].
 *
 * @param function The function marked with the annotation.
 * @param annotation The receptor annotation of the function.
 * @param supertype The [abstract type][isAbstractType] that declares the function.
 * @param handlerClass The handler class that would fail, or `null` to name no class.
 *  A function declared in an abstract class fails every handler class derived from it,
 *  so no single class is named for it.
 */
internal fun BaseClass.abstractTypeReceptorError(
    function: KSFunctionDeclaration,
    annotation: Class<out Annotation>,
    supertype: KSClassDeclaration,
    handlerClass: KSClassDeclaration? = null
): String {
    val problem = receptorAnnotationInAbstractType(
        method = function.reference(supertype),
        annotation = annotation,
        supertype = supertype.diagRef,
        kind = supertype.abstractTypeKind,
        noun = function.noun
    )
    val failure = runtimeFailure(subject = function.noun.word, handlerClass = handlerClass)
    return "$problem $failure"
}
