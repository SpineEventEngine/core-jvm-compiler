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

import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.spine.tools.core.jvm.field.given.farmDeclaration
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`RepeatedFieldType` should")
internal class RepeatedFieldTypeSpec {

    @Test
    fun `box a primitive component type`() {
        val type = RepeatedFieldType(farmDeclaration("counts"))
        type.name().toString() shouldBe "java.util.List<java.lang.Integer>"
    }

    @Test
    fun `use the declared component type for messages`() {
        val type = RepeatedFieldType(farmDeclaration("barns"))
        type.name().toString() shouldBe
                "java.util.List<io.spine.tools.core.jvm.given.base.Barn>"
        type.toString() shouldBe type.name().toString()
    }

    @Test
    fun `use 'addAll' as the primary setter`() {
        val type = RepeatedFieldType(farmDeclaration("tags"))
        type.primarySetter() shouldBe Accessor.prefix("addAll")
    }

    @Test
    fun `enumerate repeated field accessors`() {
        val type = RepeatedFieldType(farmDeclaration("tags"))
        type.accessors() shouldContainExactlyInAnyOrder setOf(
            Accessor.prefix("get"),
            Accessor.prefixAndPostfix("get", "List"),
            Accessor.prefixAndPostfix("get", "Count"),
            Accessor.prefix("set"),
            Accessor.prefix("add"),
            Accessor.prefix("addAll"),
            Accessor.prefix("clear")
        )
    }
}
