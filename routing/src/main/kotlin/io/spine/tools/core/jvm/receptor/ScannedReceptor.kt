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

import com.google.devtools.ksp.symbol.KSAnnotation
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import io.spine.base.CommandMessage
import io.spine.base.EntityState
import io.spine.core.Where
import io.spine.server.model.ReceptorRules
import io.spine.server.model.UnfilteredReceptorKind

/**
 * A receptor whose signature the runtime accepts, as the [scan][ReceptorScan] of
 * the receptors of its class sees it.
 *
 * @property signature The signature of the receptor.
 * @property rules The rules of the receptor, which tell the kind of receptors
 *   the runtime scans it with.
 * @property annotation The receptor annotation.
 * @property base The base class of the class with the receptor.
 * @property reference The reference to the receptor, as the runtime gives it.
 * @param matcher The matcher of the types of the parameters.
 */
internal class ScannedReceptor(
    val signature: JvmSignature,
    val rules: ReceptorRules,
    val annotation: Class<out Annotation>,
    val base: BaseClass,
    val reference: String,
    matcher: RuleMatcher
) {

    /**
     * The qualified name of the message type which the receptor takes.
     */
    val message: String = signature.parameters.first().className.orEmpty()

    /**
     * The qualified name of the command type which the receptor of a rejection takes,
     * or `null` if it takes none.
     */
    val origin: String? =
        if (matcher.parameterIs(signature, index = 1, cls = CommandMessage::class)) {
            signature.parameters[1].className
        } else {
            null
        }

    /**
     * The argument filter of the receptor, or `null` if it has none.
     */
    val filter: ArgumentFilter? = signature.function.argumentFilter()

    /**
     * The kind of the receptor if it cannot have an argument filter, or `null` if it can.
     */
    val unfilteredKind: UnfilteredReceptorKind? = when {
        rules == ReceptorRules.ASSIGN || rules == ReceptorRules.COMMAND_SUBSTITUTE ->
            UnfilteredReceptorKind.COMMAND_ACCEPTING
        rules == ReceptorRules.SUBSCRIBE &&
                matcher.parameterIs(signature, index = 0, cls = EntityState::class) ->
            UnfilteredReceptorKind.STATE_SUBSCRIBER
        else -> null
    }

    /**
     * The binary name of the class with the receptor.
     */
    val ownerName: String
        get() = signature.owner.binaryName ?: signature.owner.simpleName.asString()

    /**
     * The key telling the messages which the receptor receives.
     *
     * The runtime ignores the filter of a receptor of a rejection that takes the command
     * that caused the rejection.
     */
    val key: Key
        get() = Key(message = message, filter = filter.takeIf { origin == null }, origin = origin)

    /**
     * Identifies the messages that a receptor receives.
     *
     * Receptors with equal keys receive the same messages.
     */
    data class Key(val message: String, val filter: ArgumentFilter?, val origin: String?)
}

/**
 * The argument filter of a receptor, given by [Where].
 *
 * @property field The path to the field, as written in the code.
 * @property value The expected value of the field, as written in the code.
 */
internal data class ArgumentFilter(val field: String, val value: String)

/**
 * Obtains the argument filter of the receptor of this function, or `null` if
 * it has none.
 *
 * The runtime reads [Where] at the first parameter of the method.
 */
private fun KSFunctionDeclaration.argumentFilter(): ArgumentFilter? {
    val where = firstParameterAnnotations.firstOrNull { it.isOf(Where::class.java) }
        ?: return null
    val arguments = where.arguments.associate { it.name?.asString() to it.value }
    return ArgumentFilter(
        field = arguments["field"]?.toString().orEmpty(),
        value = arguments["equals"]?.toString().orEmpty()
    )
}

/**
 * The annotations of the first parameter of the method compiled from this function.
 *
 * The method takes the context parameters of the function first, then its receiver,
 * and then its value parameters. The annotations of the receiver are those
 * that the function declares with the `receiver` use-site target.
 */
private val KSFunctionDeclaration.firstParameterAnnotations: Sequence<KSAnnotation>
    get() {
        val receiver = extensionReceiver
        return when {
            contextParameters.isNotEmpty() -> contextParameters.first().annotations
            receiver != null -> receiver.annotations
            else -> parameters.firstOrNull()?.annotations.orEmpty()
        }
    }
