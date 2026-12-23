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

import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import io.spine.tools.core.jvm.field.given.farmDeclaration
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`SingularFieldType` should")
internal class SingularFieldTypeSpec {

    @Test
    fun `unbox a primitive type name`() {
        SingularFieldType(farmDeclaration("size")).name().toString() shouldBe "int"
    }

    @Test
    fun `convert a nested binary class name to the dot notation`() {
        val type = SingularFieldType(farmDeclaration("stall"))
        type.name().toString() shouldBe "io.spine.tools.core.jvm.given.base.Barn.Stall"
    }

    @Test
    fun `expose extra accessors for string fields`() {
        val accessors = SingularFieldType(farmDeclaration("name")).accessors()
        accessors shouldContain Accessor.prefixAndPostfix("get", "Bytes")
        accessors shouldContain Accessor.prefixAndPostfix("set", "Bytes")
    }

    @Test
    fun `not expose string accessors for other types`() {
        val accessors = SingularFieldType(farmDeclaration("size")).accessors()
        accessors shouldNotContain Accessor.prefixAndPostfix("get", "Bytes")
        accessors shouldContain Accessor.prefix("has")
        accessors shouldContain Accessor.prefix("get")
        accessors shouldContain Accessor.prefix("set")
        accessors shouldContain Accessor.prefix("clear")
    }

    @Test
    fun `use 'set' as the primary setter`() {
        SingularFieldType(farmDeclaration("name")).primarySetter() shouldBe
                Accessor.prefix("set")
    }

    @Test
    fun `support enum fields`() {
        val type = SingularFieldType(farmDeclaration("color"))
        type.name().toString() shouldBe "io.spine.tools.core.jvm.given.base.Color"
    }
}
