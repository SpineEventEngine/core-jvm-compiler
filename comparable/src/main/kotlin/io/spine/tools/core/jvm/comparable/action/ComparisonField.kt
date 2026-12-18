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

package io.spine.tools.core.jvm.comparable.action

import io.spine.base.FieldPath
import io.spine.tools.compiler.ast.MessageType
import io.spine.tools.compiler.ast.PrimitiveType

/**
 * A field that participates in comparison.
 *
 * @property path The field path as was passed to the option.
 */
internal sealed class ComparisonField(val path: FieldPath)

/**
 * An enum field, which participates in comparison.
 *
 * @param path The field path as was passed to the option.
 */
internal class EnumComparisonField(path: FieldPath) : ComparisonField(path)

/**
 * A primitive field, which participates in comparison.
 *
 * @param path The field path as was passed to the option.
 * @param type The field type.
 */
internal class PrimitiveComparisonField(
    path: FieldPath,
    val type: PrimitiveType
) : ComparisonField(path)

/**
 * A message field, which participates in comparison.
 *
 * @param path The field path as was passed to the option.
 * @param type The field type.
 */
internal class MessageComparisonField(
    path: FieldPath,
    val type: MessageType,
) : ComparisonField(path)

/**
 * An external message field, which participates in comparison.
 *
 * An external message is a message, Java code for which is NOT being generated
 * by the ongoing generation request. It is a dependency that is present on
 * the classpath of code generation and thus, has the [clazz] instance.
 *
 * @param path The field path as was passed to the option.
 * @param type The field type.
 * @param clazz The Java class of the field type.
 */
internal class ExternalMessageComparisonField(
    path: FieldPath,
    val type: MessageType,
    val clazz: Class<*>
) : ComparisonField(path)
