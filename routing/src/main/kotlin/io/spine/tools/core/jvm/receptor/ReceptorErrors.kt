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
import com.google.devtools.ksp.symbol.KSPropertyDeclaration
import com.google.devtools.ksp.symbol.KSTypeReference
import io.spine.server.model.DeprecatedResultError
import io.spine.server.model.MethodNoun
import io.spine.server.model.MisplacedReceptorAnnotationError
import io.spine.server.model.PropertyAccessor
import io.spine.server.model.deprecatedResult
import io.spine.server.model.handlerClassNoun
import io.spine.server.model.inheritedReceptorAnnotation
import io.spine.server.model.receptorAnnotationOnAccessor
import io.spine.server.model.receptorAnnotationOnStatic
import io.spine.server.model.unsupportedReceptorAnnotation
import io.spine.string.Diags.backtick
import io.spine.string.Diags.join
import io.spine.tools.core.jvm.ksp.processor.diagRef
import io.spine.tools.core.jvm.ksp.processor.shortName

/**
 * The name of the error that the runtime throws for a handler class with misplaced
 * receptor annotations, wrapped in backticks.
 */
private val misplacedError: String =
    backtick(MisplacedReceptorAnnotationError::class.java.simpleName)

/**
 * The name of the error that the runtime throws for a receptor returning
 * a deprecated signal type, wrapped in backticks.
 */
private val deprecatedResultError: String =
    backtick(DeprecatedResultError::class.java.simpleName)

/**
 * The word for a property in the sentence about the runtime failure.
 */
private const val PROPERTY = "property"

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
    val failure = runtimeFailure(subject = function.noun.word, handlerClass = handlerClass)
    return "$problem $failure"
}

/**
 * Describes the given accessor of a property, marked with a receptor annotation
 * that this base class does not support, and the runtime failure it leads to.
 *
 * The runtime sees the accessor as a method, so the [description][unsupportedReceptorAnnotation]
 * refers to the method of the accessor, such as `` `com.acme.TaskProcess.setStatus(Status)` ``.
 *
 * @param property The property whose accessor is marked with the annotation.
 * @param accessor The accessor marked with the annotation.
 * @param jvmName The name of the method of the accessor.
 * @param annotation The receptor annotation of the accessor.
 */
internal fun BaseClass.unsupportedAccessorError(
    property: KSPropertyDeclaration,
    accessor: PropertyAccessor,
    jvmName: String,
    annotation: Class<out Annotation>
): String {
    val problem = unsupportedReceptorAnnotation(
        baseClass = cls,
        method = property.accessorReference(accessor, jvmName),
        annotation = annotation,
        noun = MethodNoun.KOTLIN
    )
    return "$problem ${runtimeFailure(subject = PROPERTY, handlerClass = null)}"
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
    val failure = runtimeFailure(subject = function.noun.word, handlerClass = handlerClass)
    return "$problem $failure"
}

/**
 * Describes the given static function marked with a receptor annotation,
 * and the runtime failure it leads to.
 *
 * A Kotlin function annotated with [JvmStatic] in a companion object is described as
 * a method of the enclosing class, as the runtime sees it.
 *
 * @param function The static function marked with the annotation.
 * @param annotation The receptor annotation of the function.
 * @param handlerClass The handler class that would fail, or `null` to name no class.
 */
internal fun BaseClass.staticReceptorError(
    function: KSFunctionDeclaration,
    annotation: Class<out Annotation>,
    handlerClass: KSClassDeclaration? = null
): String {
    val problem = receptorAnnotationOnStatic(
        method = function.reference,
        annotation = annotation,
        noun = function.noun
    )
    val failure = runtimeFailure(subject = function.noun.word, handlerClass = handlerClass)
    return "$problem $failure"
}

/**
 * Describes the given accessor of a property of a companion object annotated with
 * [JvmStatic], marked with a receptor annotation, and the runtime failure it leads to.
 *
 * The runtime sees the accessor as a static method of the enclosing class, so
 * the [description][receptorAnnotationOnStatic] refers to that method.
 *
 * @param property The property whose accessor is marked with the annotation.
 * @param accessor The accessor marked with the annotation.
 * @param jvmName The name of the method of the accessor.
 * @param annotation The receptor annotation of the accessor.
 */
internal fun BaseClass.staticAccessorError(
    property: KSPropertyDeclaration,
    accessor: PropertyAccessor,
    jvmName: String,
    annotation: Class<out Annotation>
): String {
    val problem = receptorAnnotationOnStatic(
        method = property.accessorReference(accessor, jvmName),
        annotation = annotation,
        noun = MethodNoun.KOTLIN
    )
    return "$problem ${runtimeFailure(subject = PROPERTY, handlerClass = null)}"
}

/**
 * Describes the given accessor of a property marked with a receptor annotation,
 * and the runtime failure it leads to.
 *
 * @param property The property whose accessor is marked with the annotation.
 * @param accessor The accessor marked with the annotation.
 * @param annotation The receptor annotation of the accessor.
 */
internal fun BaseClass.accessorReceptorError(
    property: KSPropertyDeclaration,
    accessor: PropertyAccessor,
    annotation: Class<out Annotation>
): String {
    val problem = receptorAnnotationOnAccessor(
        property = property.reference,
        annotation = annotation,
        accessor = accessor
    )
    return "$problem ${runtimeFailure(subject = PROPERTY, handlerClass = null)}"
}

/**
 * Describes the given receptor which returns a deprecated signal type,
 * and the runtime failure it leads to.
 *
 * @param function The receptor.
 * @param type The qualified name of the deprecated type,
 *   one of the keys of [DeprecatedResultError.replacements].
 */
internal fun BaseClass.deprecatedResultError(
    function: KSFunctionDeclaration,
    type: String
): String {
    val problem = deprecatedResult(
        method = function.reference,
        type = type,
        noun = function.noun
    )
    val failure = runtimeFailure(
        subject = function.noun.word,
        handlerClass = null,
        error = deprecatedResultError
    )
    return "$problem $failure"
}

/**
 * Says that the given handler class deriving from this base class, or any such class
 * with the given [subject] if [handlerClass] is `null`, would fail at runtime
 * with the given [error].
 *
 * @param subject The word for the declaration with the problem, such as `function`.
 * @param handlerClass The handler class that would fail, or `null` to name no class.
 * @param error The name of the error the runtime throws, wrapped in backticks.
 */
internal fun BaseClass.runtimeFailure(
    subject: String,
    handlerClass: KSClassDeclaration?,
    error: String = misplacedError
): String {
    val classNoun = handlerClassNoun(cls)
    val failing = if (handlerClass != null) {
        "The $classNoun class ${handlerClass.diagRef}"
    } else {
        "Any $classNoun class with this $subject"
    }
    return "$failing would fail at runtime with $error."
}

/**
 * Obtains the reference to this function in diagnostic messages, wrapped in backticks.
 *
 * For example: `` `com.acme.TaskProcess.on(TaskAdded)` ``.
 */
private val KSFunctionDeclaration.reference: String
    get() = backtick(plainReference)

/**
 * Obtains the reference to this function in diagnostic messages, without backticks.
 *
 * The reference gives the qualified name of the class of the method, the name of
 * the function, and the simple names of the parameter types. The parameters of
 * the method start with the context parameters and the receiver of the function, if any.
 *
 * The class of the method is the declaring class, except for a function of a companion
 * object annotated with [JvmStatic], which is referenced as the static method
 * of the enclosing class, as the runtime sees it.
 *
 * The format is close to the one in which the runtime references methods.
 * Unlike the runtime, it names nested classes with dots and gives parameter types
 * as declared in the code, for example, a type variable instead of its bound.
 */
internal val KSFunctionDeclaration.plainReference: String
    get() {
        val owner = modelClass ?: parentDeclaration
        val declaringClass = owner?.qualifiedName?.asString()
        val name = listOfNotNull(declaringClass, shortName).joinToString(".")
        val types = contextParameters.map { it.type } +
                listOfNotNull(extensionReceiver) +
                parameters.map { it.type }
        return "$name(${join(types.map { it.simpleTypeName() })})"
    }

/**
 * Obtains the reference to this property in diagnostic messages, which gives
 * the qualified name of the declaring class and the name of the property,
 * wrapped in backticks.
 *
 * For example: `` `com.acme.TaskProcess.lastStatus` ``.
 */
private val KSPropertyDeclaration.reference: String
    get() = backtick(qualifiedName?.asString() ?: simpleName.asString())

/**
 * Obtains the reference to the method of the given accessor of this property,
 * wrapped in backticks.
 *
 * For example: `` `com.acme.TaskProcess.setLastStatus(StatusReported)` ``.
 *
 * The method of an accessor of an extension property takes the receiver
 * as its first parameter, for example: `` `com.acme.TaskProcess.getLabel(Task)` ``.
 */
private fun KSPropertyDeclaration.accessorReference(
    accessor: PropertyAccessor,
    jvmName: String
): String {
    val declaringClass = (modelClass ?: parentDeclaration)?.qualifiedName?.asString()
    val name = listOfNotNull(declaringClass, jvmName).joinToString(".")
    val receiver = extensionReceiver?.simpleTypeName()
    val value = when (accessor) {
        PropertyAccessor.GETTER -> null
        PropertyAccessor.SETTER -> type.simpleTypeName()
    }
    val parameters = listOfNotNull(receiver, value)
    return backtick("$name(${join(parameters)})")
}

/**
 * Obtains the simple name of the type this reference points to.
 */
private fun KSTypeReference.simpleTypeName(): String =
    resolve().declaration.simpleName.asString()

/**
 * Obtains the noun for this function in diagnostic messages:
 * [MethodNoun.JAVA] for a function declared in Java code, in the sources or
 * in a library, and [MethodNoun.KOTLIN] otherwise.
 */
internal val KSFunctionDeclaration.noun: MethodNoun
    get() = if (isJava) MethodNoun.JAVA else MethodNoun.KOTLIN
