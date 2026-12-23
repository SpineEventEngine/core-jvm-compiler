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

package io.spine.tools.core.jvm.field

import com.google.common.testing.EqualsTester
import io.kotest.matchers.shouldBe
import io.spine.testing.ClassTest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`Accessor` should")
internal class AccessorSpec : ClassTest<Accessor>(Accessor::class.java) {

    @Test
    fun `create a prefix-only template`() {
        Accessor.prefix("get").toString() shouldBe "get%s"
    }

    @Test
    fun `create a template with a prefix and a postfix`() {
        Accessor.prefixAndPostfix("get", "Map").toString() shouldBe "get%sMap"
    }

    @Test
    fun `provide equality based on the template`() {
        EqualsTester()
            .addEqualityGroup(Accessor.prefix("get"), Accessor.prefixAndPostfix("get", ""))
            .addEqualityGroup(Accessor.prefix("set"))
            .addEqualityGroup(Accessor.prefixAndPostfix("get", "Count"))
            .testEquals()
    }
}
