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
import io.spine.tools.compiler.ast.event.fieldOptionDiscovered
import io.spine.tools.compiler.ast.event.messageOptionDiscovered
import io.spine.tools.compiler.ast.messageType
import io.spine.tools.core.annotation.given.apiOption
import io.spine.tools.core.annotation.given.stringField
import io.spine.tools.core.annotation.given.fileOptionMatchedWithMessage
import io.spine.tools.core.annotation.given.messageName
import io.spine.tools.core.annotation.given.testFile
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`MessageAnnotationsView` should route")
internal class MessageAnnotationsViewSpec {

    @Test
    fun `'FileOptionMatched' to the target message type`() {
        val event = fileOptionMatchedWithMessage()
        MessageAnnotationsView.route(event) shouldBe setOf(messageName)
    }

    @Test
    fun `'MessageOptionDiscovered' to the subject type`() {
        val event = messageOptionDiscovered {
            file = testFile
            subject = messageType {
                name = messageName
                file = testFile
            }
            option = apiOption("internal_type")
        }
        MessageAnnotationsView.route(event) shouldBe messageName
    }

    @Test
    fun `'FieldOptionDiscovered' to the declaring type`() {
        val event = fieldOptionDiscovered {
            file = testFile
            subject = stringField("value", messageName)
            option = apiOption("internal")
        }
        MessageAnnotationsView.route(event) shouldBe messageName
    }
}
