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

package io.spine.tools.core.jvm.ksp.processor

import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.Origin.JAVA
import com.google.devtools.ksp.symbol.Origin.JAVA_LIB

/**
 * Obtains the short name of the function.
 *
 * @returns just a name without braces.
 */
public val KSFunctionDeclaration.shortName: String
    get() = simpleName.getShortName()

/**
 * Selects either diagnostic message depending on
 * the [origin][KSFunctionDeclaration.origin] of the declaration.
 *
 * For origins [JAVA] and [JAVA_LIB] the value of the [java] parameter is returned.
 * Otherwise, the [kotlin] string is returned.
 */
public fun KSFunctionDeclaration.msg(kotlin: String, java: String): String =
    if (origin == JAVA || origin == JAVA_LIB) {
        java
    } else {
        kotlin
    }

/**
 * Obtains the text for referencing this function in a diagnostic message.
 */
public val KSFunctionDeclaration.diagRef: String
    get() {
        val shortRef = "`$shortName()`"
        return msg("function $shortRef", "method $shortRef")
    }
