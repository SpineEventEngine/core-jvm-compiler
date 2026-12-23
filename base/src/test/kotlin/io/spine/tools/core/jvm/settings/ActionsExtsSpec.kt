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

package io.spine.tools.core.jvm.settings

import com.google.protobuf.Any
import com.google.protobuf.StringValue
import com.google.protobuf.stringValue
import io.kotest.matchers.shouldBe
import io.spine.protobuf.pack
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Extensions for `ActionMap` should")
internal class ActionsExtsSpec {

    @Test
    fun `provide the default 'Any' as the no-parameter marker`() {
        noParameter shouldBe Any.getDefaultInstance()
    }

    @Test
    fun `keep values which are already packed`() {
        val packed = stringValue { value = "already packed" }.pack()
        val map: ActionMap = mapOf("custom.Action" to packed)

        map.pack() shouldBe mapOf("custom.Action" to packed)
    }

    @Test
    fun `pack message values`() {
        val raw = stringValue { value = "raw" }
        val map: ActionMap = mapOf("custom.Action" to raw)

        val packed = map.pack()
        packed.getValue("custom.Action").unpack(StringValue::class.java) shouldBe raw
    }
}
