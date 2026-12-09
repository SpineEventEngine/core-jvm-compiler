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
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.Origin
import io.spine.server.model.MethodNoun
import io.spine.server.model.MisplacedReceptorAnnotationError
import io.spine.server.model.handlerClassNoun
import io.spine.server.model.inheritedReceptorAnnotation
import io.spine.server.model.unsupportedReceptorAnnotation
import io.spine.string.Diags.backtick
import io.spine.string.Diags.join
import io.spine.tools.core.jvm.ksp.processor.diagRef
import io.spine.tools.core.jvm.ksp.processor.shortName

/**
 * The name of the error that the runtime throws for a handler class with misplaced
 * receptors, wrapped in backticks.
 */
private val runtimeError: String = backtick(MisplacedReceptorAnnotationError::class.java.simpleName)

/**
 * Describes the given function marked with a receptor annotation that this base class
 * does not support, and the runtime failure it leads to.
 *
 * The [description][unsupportedReceptorAnnotation] of the problem is followed by the sentence
 * saying that the handler class would fail at runtime with [MisplacedReceptorAnnotationError].
 *
 * @param function The function marked with the annotation.
 * @param annotation The receptor annotation of the function.
 * @param handlerClass The handler class that would fail, or `null` to name no class.
 *  A function declared in an abstract class fails every handler class derived from it,
 *  so no single class is named for it.
 */
internal fun BaseClass.unsupportedReceptorError(
    function: KSFunctionDeclaration,
    annotation: Class<out Annotation>,
    handlerClass: KSClassDeclaration? = null
): String {
    val problem = unsupportedReceptorAnnotation(
        baseClass = cls,
        method = function.reference,
        annotation = annotation,
        noun = function.noun
    )
    return "$problem ${runtimeFailure(function = function, handlerClass = handlerClass)}"
}

/**
 * Describes the given function that a supertype of the given handler class declares
 * with a receptor annotation that this base class supports, and the runtime failure
 * it leads to.
 *
 * The [description][inheritedReceptorAnnotation] of the problem is followed by the sentence
 * saying that the handler class would fail at runtime with [MisplacedReceptorAnnotationError].
 *
 * @param function The function marked with the annotation.
 * @param annotation The receptor annotation of the function.
 * @param handlerClass The handler class that inherits the function.
 */
internal fun BaseClass.inheritedReceptorError(
    function: KSFunctionDeclaration,
    annotation: Class<out Annotation>,
    handlerClass: KSClassDeclaration
): String {
    val problem = inheritedReceptorAnnotation(
        baseClass = cls,
        method = function.reference,
        annotation = annotation,
        handlerClass = handlerClass.diagRef,
        noun = function.noun
    )
    return "$problem ${runtimeFailure(function = function, handlerClass = handlerClass)}"
}

/**
 * Says that the given handler class deriving from this base class, or any such class
 * with the given [function] if [handlerClass] is `null`, would fail at runtime.
 */
private fun BaseClass.runtimeFailure(
    function: KSFunctionDeclaration,
    handlerClass: KSClassDeclaration?
): String {
    val classNoun = handlerClassNoun(cls)
    val failing = if (handlerClass != null) {
        "The $classNoun class ${handlerClass.diagRef}"
    } else {
        "Any $classNoun class with this ${function.noun}"
    }
    return "$failing would fail at runtime with $runtimeError."
}

/**
 * Obtains the reference to this function in diagnostic messages.
 *
 * The reference gives the qualified name of the declaring class, the name of
 * the function, and the simple names of the parameter types, wrapped in backticks.
 * For example: `` `com.acme.TaskProcess.on(TaskAdded)` ``.
 *
 * The format is close to the one in which the runtime references methods.
 * Unlike the runtime, it names nested classes with dots and gives parameter types
 * as declared in the code, for example, a type variable instead of its bound.
 */
private val KSFunctionDeclaration.reference: String
    get() {
        val declaringClass = parentDeclaration?.qualifiedName?.asString()
        val name = listOfNotNull(declaringClass, shortName).joinToString(".")
        val parameterTypes = parameters.map {
            it.type.resolve().declaration.simpleName.asString()
        }
        return backtick("$name(${join(parameterTypes)})")
    }

/**
 * Obtains the noun for this function in diagnostic messages:
 * [MethodNoun.JAVA] for a function declared in Java code, in the sources or
 * in a library, and [MethodNoun.KOTLIN] otherwise.
 */
private val KSFunctionDeclaration.noun: MethodNoun
    get() = when (origin) {
        Origin.JAVA, Origin.JAVA_LIB -> MethodNoun.JAVA
        else -> MethodNoun.KOTLIN
    }
