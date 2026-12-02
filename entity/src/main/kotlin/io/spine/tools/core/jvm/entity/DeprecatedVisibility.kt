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

package io.spine.tools.core.jvm.entity

import com.google.protobuf.GeneratedMessage.GeneratedExtension
import io.spine.option.EntityOption
import io.spine.option.EntityOption.Visibility
import io.spine.option.EntityOption.Visibility.DEFAULT
import io.spine.option.EntityOption.Visibility.FULL
import io.spine.option.EntityOption.Visibility.NONE
import io.spine.option.EntityOption.Visibility.QUERY
import io.spine.option.EntityOption.Visibility.SUBSCRIBE
import io.spine.option.EntityOption.Visibility.UNRECOGNIZED
import io.spine.option.OptionsProto
import io.spine.protobuf.isNotDefault
import io.spine.tools.compiler.Compilation
import io.spine.tools.compiler.ast.MessageType
import io.spine.tools.compiler.ast.Option
import io.spine.tools.compiler.ast.boolValue
import io.spine.tools.compiler.ast.findOption
import io.spine.tools.compiler.ast.qualifiedName
import io.spine.tools.compiler.ast.unpack
import io.spine.tools.compiler.type.TypeSystem

/**
 * Prints a build warning if this entity state sets the deprecated `visibility` field
 * of the `(entity)` option to `NONE`, `SUBSCRIBE`, `QUERY`, or `FULL`.
 *
 * The `(internal_type)` option of a message and the `(internal_all)` option of its file
 * tell whether the message is internal to its Bounded Context. The first of the following
 * rules that applies gives the status:
 *
 *  1. The `(internal_type)` option of the message, if set.
 *  2. The deprecated `(entity).visibility`: `NONE` makes the message internal, while `SUBSCRIBE`,
 *     `QUERY`, and `FULL` do not. `DEFAULT` has no effect.
 *  3. The `(internal_all)` option of the file, if set.
 *  4. Otherwise, the message is not internal.
 *
 * The warning tells what to write instead of `visibility`, so that the message keeps its
 * current status: internal or not.
 *
 * `DEFAULT` gets no warning: it has no effect, and it cannot be told apart from
 * an absent value, since descriptors do not store the zero value of the field.
 * A value unknown to this version of the `Visibility` enum gets no warning either.
 *
 * The warning refers to the `(entity)` option if the option has a source location.
 * Otherwise, it refers to the declaration of the message. The option has no source
 * location when its value is set via a field, as in `option (entity).visibility = FULL`.
 *
 * @param typeSystem The type system for finding the options of the file declaring the message.
 * @throws IllegalStateException if the [typeSystem] does not know this message.
 */
internal fun MessageType.warnIfDeprecatedVisibility(typeSystem: TypeSystem) {
    val option = findOption<EntityOption>() ?: return
    val visibility = option.unpack<EntityOption>().visibility
    val internalByVisibility = when (visibility) {
        NONE -> true
        SUBSCRIBE, QUERY, FULL -> false
        DEFAULT, UNRECOGNIZED -> return
    }
    val header = checkNotNull(typeSystem.findMessage(name)) {
        "The type system does not know the message `$qualifiedName`."
    }.second
    val status = VisibilityStatus(
        visibility = visibility,
        internalByVisibility = internalByVisibility,
        internalType = optionList.findBool(OptionsProto.internalType),
        internalAll = header.optionList.findBool(OptionsProto.internalAll)
    )
    val location = option.span.takeIf { it.isNotDefault() } ?: span
    Compilation.warning(file, location) {
        status.warningFor(qualifiedName)
    }
}

/**
 * Obtains the value of the Boolean option defined by the given [extension],
 * or `null` if this list does not have the option.
 *
 * The option is found by its number, which no other option of the same options message,
 * such as `MessageOptions` or `FileOptions`, may have.
 *
 * An explicit `false` is returned as such because it overrides the lower-priority
 * rules listed in [warnIfDeprecatedVisibility].
 */
private fun List<Option>.findBool(extension: GeneratedExtension<*, Boolean>): Boolean? =
    find { it.number == extension.number }?.boolValue

/**
 * The options of an entity state that decide whether it is internal.
 *
 * @property visibility The value of `(entity).visibility`, neither `DEFAULT` nor `UNRECOGNIZED`.
 * @property internalByVisibility Tells if the [visibility] makes the message internal.
 * @property internalType The value of the `(internal_type)` option of the message, if set.
 * @property internalAll The value of the `(internal_all)` option of the file, if set.
 */
private class VisibilityStatus(
    val visibility: Visibility,
    val internalByVisibility: Boolean,
    val internalType: Boolean?,
    val internalAll: Boolean?
) {

    /**
     * Tells if the message is internal now.
     *
     * The `(internal_all)` option does not count here because the [visibility] takes
     * precedence over it.
     */
    private val internal: Boolean
        get() = internalType ?: internalByVisibility

    /**
     * Composes the text of the warning for the message with the given qualified name.
     */
    fun warningFor(type: String): String =
        "The message `$type` sets the `(entity).visibility` option to `${visibility.name}`." +
                " The `(entity).visibility` option is deprecated: please use" +
                " the `(internal_type)` or `(internal_all)` option instead." +
                " ${advice()}${readingNote()}"

    private fun advice(): String {
        val removeVisibility = "For this message, remove `visibility` from the `(entity)` option"
        return when {
            internalType != null ->
                "$removeVisibility: it has no effect because the message sets" +
                        " the `(internal_type)` option."
            internalByVisibility && internalAll == true ->
                "$removeVisibility: the `(internal_all)` option of the file already makes" +
                        " the message internal."
            internalByVisibility ->
                "$removeVisibility and add `option (internal_type) = true;`" +
                        " to keep the message internal."
            internalAll == true ->
                "$removeVisibility and add `option (internal_type) = false;` to keep" +
                        " the message available outside its Bounded Context, despite" +
                        " the `(internal_all)` option of the file."
            else ->
                "$removeVisibility: without it, the message stays available outside" +
                        " its Bounded Context."
        }
    }

    /**
     * Returns a note that a message which is not internal can be both subscribed to
     * and queried, or an empty string.
     *
     * The note is returned only if the [visibility] is `SUBSCRIBE` or `QUERY`,
     * and the message is not internal.
     */
    private fun readingNote(): String =
        if (!internal && (visibility == SUBSCRIBE || visibility == QUERY)) {
            " An entity state that is not internal can be both subscribed to and queried."
        } else {
            ""
        }
}
