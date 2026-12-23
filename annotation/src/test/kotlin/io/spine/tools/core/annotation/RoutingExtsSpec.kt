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

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.spine.tools.core.annotation.given.enumName
import io.spine.tools.core.annotation.given.fileOptionMatchedWithEnum
import io.spine.tools.core.annotation.given.fileOptionMatchedWithMessage
import io.spine.tools.core.annotation.given.fileOptionMatchedWithService
import io.spine.tools.core.annotation.given.messageName
import io.spine.tools.core.annotation.given.serviceTestName
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Routing extensions for `FileOptionMatched` should")
internal class RoutingExtsSpec {

    @Test
    fun `route to a message type`() {
        fileOptionMatchedWithMessage().toMessageTypeName() shouldBe setOf(messageName)
        fileOptionMatchedWithEnum().toMessageTypeName().shouldBeEmpty()
    }

    @Test
    fun `route to an enum type`() {
        fileOptionMatchedWithEnum().toEnumTypeName() shouldBe setOf(enumName)
        fileOptionMatchedWithMessage().toEnumTypeName().shouldBeEmpty()
    }

    @Test
    fun `route to a service`() {
        fileOptionMatchedWithService().toServiceName() shouldBe setOf(serviceTestName)
        fileOptionMatchedWithMessage().toServiceName().shouldBeEmpty()
    }
}
