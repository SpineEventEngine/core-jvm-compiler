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

package io.spine.tools.core.jvm

import io.spine.tools.java.reference
import kotlin.text.RegexOption.DOT_MATCHES_ALL

/**
 * Tells if [javaCode] contains a class that implements the given [superInterface].
 */
fun implementsInterface(javaCode: String, superInterface: Class<*>): Boolean {
    val regex = Regex("implements[^{}]*${superInterface.reference}[^{}]*\\{", DOT_MATCHES_ALL)
    return regex.containsMatchIn(javaCode)
}
