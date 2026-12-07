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

import io.spine.server.model.MethodNoun
import io.spine.server.model.MisplacedReceptorError
import io.spine.server.model.handlerClassNoun
import io.spine.server.model.inheritedReceptor
import io.spine.server.model.unsupportedReceptor
import io.spine.string.Diags.backtick

/**
 * The name of the error which the runtime throws for a handler class with misplaced
 * receptors, wrapped in backticks.
 */
private val runtimeError: String = backtick(MisplacedReceptorError::class.java.simpleName)

/**
 * Describes a function marked with a receptor annotation which this base class
 * does not support, and the runtime failure it leads to.
 *
 * The [description][unsupportedReceptor] of the problem is followed by the sentence
 * telling that the handler class would fail at runtime with [MisplacedReceptorError].
 *
 * @param method The reference to the function, ready for the text.
 * @param annotation The receptor annotation of the function.
 * @param noun The word for the function, as [unsupportedReceptor] expects it.
 * @param handlerClass The reference to the handler class which would fail, ready for
 *  the text, or `null` to name no class. A function declared in an abstract class fails
 *  every handler class derived from it, so no single class is named for it.
 */
internal fun BaseClass.unsupportedReceptorError(
    method: String,
    annotation: Class<out Annotation>,
    noun: MethodNoun,
    handlerClass: String? = null
): String {
    val problem = unsupportedReceptor(
        baseClass = cls,
        method = method,
        annotation = annotation,
        noun = noun
    )
    return "$problem ${runtimeFailure(handlerClass = handlerClass, noun = noun)}"
}

/**
 * Describes a function that a supertype of a handler class declares with a receptor
 * annotation which this base class supports, and the runtime failure it leads to.
 *
 * The [description][inheritedReceptor] of the problem is followed by the sentence
 * telling that the handler class would fail at runtime with [MisplacedReceptorError].
 *
 * @param method The reference to the function, ready for the text.
 * @param annotation The receptor annotation of the function.
 * @param handlerClass The reference to the handler class, ready for the text.
 * @param noun The word for the function, as [inheritedReceptor] expects it.
 */
internal fun BaseClass.inheritedReceptorError(
    method: String,
    annotation: Class<out Annotation>,
    handlerClass: String,
    noun: MethodNoun
): String {
    val problem = inheritedReceptor(
        baseClass = cls,
        method = method,
        annotation = annotation,
        handlerClass = handlerClass,
        noun = noun
    )
    return "$problem ${runtimeFailure(handlerClass = handlerClass, noun = noun)}"
}

/**
 * Tells that the given handler class deriving from this base class, or any such class
 * with the function if [handlerClass] is `null`, would fail at runtime.
 */
private fun BaseClass.runtimeFailure(handlerClass: String?, noun: MethodNoun): String {
    val classNoun = handlerClassNoun(cls)
    val failing = if (handlerClass != null) {
        "The $classNoun class $handlerClass"
    } else {
        "Any $classNoun class with this $noun"
    }
    return "$failing would fail at runtime with $runtimeError."
}
