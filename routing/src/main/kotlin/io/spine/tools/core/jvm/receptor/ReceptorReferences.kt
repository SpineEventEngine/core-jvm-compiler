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
import com.google.devtools.ksp.symbol.KSValueParameter
import io.spine.server.model.PropertyAccessor
import io.spine.string.Diags.backtick
import io.spine.string.Diags.join
import io.spine.tools.core.jvm.ksp.processor.shortName

/**
 * Obtains the reference to the method of this function in diagnostic messages,
 * wrapped in backticks.
 *
 * For example: `` `com.acme.TaskProcess.on(TaskAdded)` ``.
 *
 * @param owner The class of the method. By default, it is the [class][modelClass] of
 *   the static method if the function has two. See [plainReference] for the details.
 */
internal fun KSFunctionDeclaration.reference(owner: KSClassDeclaration? = modelClass): String =
    backtick(plainReference(owner))

/**
 * Obtains the reference to the method of this function in diagnostic messages,
 * without backticks.
 *
 * The reference gives the qualified name of the class of the method, the name of
 * the function, and the simple names of the parameter types. The parameters of
 * the method start with the context parameters and the receiver of the function, if any.
 *
 * The format is close to the one in which the runtime references methods.
 * Unlike the runtime, it names nested classes with dots and gives parameter types
 * as declared in the code, for example, a type variable instead of its bound.
 *
 * @param owner The class of the method. It matters for a function of a companion object
 *   annotated with [JvmStatic], which has [two methods][methodOwners].
 * @param valueParameters The parameters of the function which the method takes.
 *   An overload generated for a function annotated with [JvmOverloads] takes only some of them.
 */
internal fun KSFunctionDeclaration.plainReference(
    owner: KSClassDeclaration?,
    valueParameters: List<KSValueParameter> = parameters
): String {
    val parameterTypes = contextParameters.map { it.type } +
            listOfNotNull(extensionReceiver) +
            valueParameters.map { it.type }
    return methodReference(owner = owner, name = shortName, parameterTypes = parameterTypes)
}

/**
 * Obtains the reference to this property in diagnostic messages, which gives
 * the qualified name of the declaring class and the name of the property,
 * wrapped in backticks.
 *
 * For example: `` `com.acme.TaskProcess.lastStatus` ``.
 */
internal val KSPropertyDeclaration.reference: String
    get() = backtick(qualifiedName?.asString() ?: simpleName.asString())

/**
 * Obtains the reference to the method of this accessor with the given name,
 * wrapped in backticks.
 *
 * For example: `` `com.acme.TaskProcess.setLastStatus(StatusReported)` ``.
 *
 * The method of an accessor of an extension property takes the receiver
 * as its first parameter, for example: `` `com.acme.TaskProcess.getLabel(Task)` ``.
 */
internal fun AccessorMethod.reference(jvmName: String): String {
    val value = when (kind) {
        PropertyAccessor.GETTER -> null
        PropertyAccessor.SETTER -> property.type
    }
    val parameterTypes = listOfNotNull(property.extensionReceiver, value)
    return backtick(
        methodReference(owner = owner.cls, name = jvmName, parameterTypes = parameterTypes)
    )
}

/**
 * Obtains the reference to the method of the given class with the given name
 * and parameter types, without backticks.
 */
private fun methodReference(
    owner: KSClassDeclaration?,
    name: String,
    parameterTypes: List<KSTypeReference>
): String {
    val qualifiedName = listOfNotNull(owner?.qualifiedName?.asString(), name).joinToString(".")
    return "$qualifiedName(${join(parameterTypes.map { it.simpleTypeName() })})"
}

/**
 * Obtains the simple name of the type this reference points to.
 */
private fun KSTypeReference.simpleTypeName(): String =
    resolve().declaration.simpleName.asString()
