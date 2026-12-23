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

package io.spine.tools.core.jvm.base

import io.spine.base.FieldPath
import io.spine.base.fieldPath
import io.spine.tools.compiler.ast.Field
import io.spine.tools.compiler.ast.MessageType
import io.spine.tools.compiler.ast.field
import io.spine.tools.compiler.type.TypeSystem

/**
 * Tells if this [FieldPath] doesn't denote a nested field.
 */
public val FieldPath.isNotNested: Boolean
    get() = fieldNameList.size == 1

/**
 * Returns this [FieldPath] as a single [String], where the field names
 * are separated with a dot.
 *
 * For example, `citizen.passport.firstName`.
 */
public val FieldPath.joined: String
    get() = fieldNameList.joinToString(".")

/**
 * Returns the root field's name of this [FieldPath].
 *
 * @throws [NoSuchElementException] if the path is empty.
 */
public val FieldPath.root: String
    get() = fieldNameList.first()

/**
 * Resolves the given [FieldPath] against the given [MessageType] within
 * this [TypeSystem].
 *
 * This method navigates through the nested messages and fields as specified by
 * the [fieldPath], returning the final [Field] that the path points to.
 *
 * @param fieldPath The field path to resolve.
 * @param message The message where the root of the [fieldPath] is declared.
 */
public fun TypeSystem.resolve(fieldPath: FieldPath, message: MessageType): Field {
    val currentField = message.field(fieldPath.root)
    if (fieldPath.isNotNested) {
        return currentField
    }

    check(currentField.type.isMessage) {
        "Can't resolve the field path `$fieldPath` because `${currentField.name}` segment " +
                "doesn't denote a message. The type of this field is `${currentField.type}`. " +
                "Only messages can have nested field."
    }

    val currentFieldMessage = currentField.type.message
    val remainingFields = fieldPath.fieldNameList.drop(1)
    val remainingPath = fieldPath { fieldName.addAll(remainingFields) }
    val nextMessageInfo = findMessage(currentFieldMessage)

    check(nextMessageInfo != null) {
        "`$currentFieldMessage` was not found in the passed Proto files or their dependencies."
    }

    val nextMessage = nextMessageInfo.first
    return resolve(remainingPath, nextMessage)
}
