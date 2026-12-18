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

package io.spine.tools.core.annotation

import io.kotest.matchers.shouldBe
import io.spine.tools.compiler.ast.enumType
import io.spine.tools.compiler.ast.event.enumOptionDiscovered
import io.spine.tools.core.annotation.given.apiOption
import io.spine.tools.core.annotation.given.enumName
import io.spine.tools.core.annotation.given.fileOptionMatchedWithEnum
import io.spine.tools.core.annotation.given.testFile
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`EnumAnnotationsView` should route")
internal class EnumAnnotationsViewSpec {

    @Test
    fun `'FileOptionMatched' to the target enum type`() {
        val event = fileOptionMatchedWithEnum()
        EnumAnnotationsView.route(event) shouldBe setOf(enumName)
    }

    @Test
    fun `'EnumOptionDiscovered' to the subject type`() {
        val event = enumOptionDiscovered {
            file = testFile
            subject = enumType {
                name = enumName
                file = testFile
            }
            option = apiOption("deprecated")
        }
        EnumAnnotationsView.route(event) shouldBe enumName
    }
}
