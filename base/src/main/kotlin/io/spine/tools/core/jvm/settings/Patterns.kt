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

@file:JvmName("Patterns")

package io.spine.tools.core.jvm.settings

import io.spine.tools.compiler.ast.MessageType
import io.spine.tools.compiler.ast.matches
import io.spine.tools.core.jvm.settings.Pattern.KindCase.FILE
import io.spine.tools.core.jvm.settings.Pattern.KindCase.TYPE
import io.spine.tools.core.jvm.settings.TypePattern.ValueCase.EXPECTED_TYPE
import io.spine.tools.core.jvm.settings.TypePattern.ValueCase.REGEX

/**
 * Tells if this pattern matches the given [type].
 *
 * @see io.spine.tools.compiler.ast.FilePattern.matches
 * @see TypePattern.matches
 */
public fun Pattern.matches(type: MessageType): Boolean {
    return when (kindCase) {
        FILE -> file.matches(type.file)
        TYPE -> this@matches.type.matches(type)
        else -> false
    }
}

/**
 * Tells if this type pattern matches the given type.
 *
 * @see Pattern.matches
 * @see io.spine.tools.compiler.ast.FilePattern.matches
 */
public fun TypePattern.matches(type: MessageType): Boolean {
    val qualifiedName = type.qualifiedName
    return when (valueCase) {
        EXPECTED_TYPE -> expectedType.value == qualifiedName
        REGEX -> Regex(regex).matches(qualifiedName)
        else -> false
    }
}
