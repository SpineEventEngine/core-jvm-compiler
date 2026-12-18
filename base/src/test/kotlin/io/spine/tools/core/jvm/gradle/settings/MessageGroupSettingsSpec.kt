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

package io.spine.tools.core.jvm.gradle.settings

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.maps.shouldContainKey
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.spine.tools.core.jvm.field.AddFieldClass
import io.spine.tools.core.jvm.gradle.given.newProject
import io.spine.tools.core.jvm.settings.pattern
import io.spine.tools.core.jvm.settings.typePattern
import io.spine.tools.proto.code.protoTypeName
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`MessageGroupSettings` should")
internal class MessageGroupSettingsSpec {

    private lateinit var settings: MessageGroupSettings

    private val pattern = pattern {
        type = typePattern {
            expectedType = protoTypeName { value = FARM_TYPE }
        }
    }

    @BeforeEach
    fun createSettings() {
        settings = MessageGroupSettings(newProject(), pattern)
    }

    @Test
    fun `require at least one action`() {
        shouldThrow<IllegalStateException> {
            settings.toProto()
        }
    }

    @Test
    fun `mark fields with a custom class`() {
        settings.markFieldsAs("custom.FieldSupertype")
        settings.actions().actionMap shouldContainKey AddFieldClass::class.java.name
    }

    @Test
    fun `convert itself to Protobuf`() {
        settings.useAction(ACTION)
        val proto = settings.toProto()
        proto.pattern shouldBe pattern
        proto.actions.actionMap shouldContainKey ACTION
    }

    @Test
    fun `describe itself with the pattern`() {
        settings.toString() shouldContain FARM_TYPE
    }

    private companion object {
        const val ACTION = "custom.Action"
        const val FARM_TYPE = "given.base.Farm"
    }
}
