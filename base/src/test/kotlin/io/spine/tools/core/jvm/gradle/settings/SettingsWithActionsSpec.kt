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

import com.google.protobuf.StringValue
import com.google.protobuf.stringValue
import io.kotest.matchers.maps.shouldContainKey
import io.kotest.matchers.shouldBe
import io.spine.tools.compiler.jvm.render.ImplementInterface
import io.spine.tools.compiler.jvm.render.SuperInterface
import io.spine.tools.core.jvm.gradle.given.newProject
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("`SettingsWithActions` should")
internal class SettingsWithActionsSpec {

    private lateinit var settings: UuidSettings

    /**
     * The name of the interface action as used by [SettingsWithActions.markAs] methods.
     */
    private val implementInterface = ImplementInterface::class.java.name

    @BeforeEach
    fun createSettings() {
        settings = UuidSettings(newProject())
    }

    private fun action(className: String) =
        settings.actions().actionMap.getValue(className)

    private companion object {
        const val ACTION = "custom.Action"
    }

    @Test
    fun `mark messages with an interface`() {
        settings.markAs("custom.Interface")
        val parameter = action(implementInterface).unpack(SuperInterface::class.java)
        parameter.name shouldBe "custom.Interface"
    }

    @Test
    fun `mark messages with a generic interface`() {
        settings.markAs("custom.Generic", listOf("A", "B"))
        val parameter = action(implementInterface).unpack(SuperInterface::class.java)
        parameter.name shouldBe "custom.Generic"
        parameter.genericArgumentList shouldBe listOf("A", "B")
    }

    @Nested inner class
    `apply custom actions` {

        @Test
        fun `without a parameter`() {
            settings.useAction(ACTION)
            settings.actions().actionMap shouldContainKey ACTION
        }

        @Test
        fun `with a message parameter`() {
            val parameter = stringValue { value = "param" }
            settings.useAction(ACTION, parameter)
            action(ACTION).unpack(StringValue::class.java) shouldBe parameter
        }

        @Test
        fun `with a string parameter`() {
            settings.useAction(ACTION, "param")
            action(ACTION).unpack(StringValue::class.java).value shouldBe "param"
        }

        @Test
        fun `passed as a collection`() {
            settings.useActions(listOf("custom.One", "custom.Two"))
            val map = settings.actions().actionMap
            map shouldContainKey "custom.One"
            map shouldContainKey "custom.Two"
        }

        @Test
        fun `passed as a vararg`() {
            settings.useActions("custom.One", "custom.Two")
            val map = settings.actions().actionMap
            map shouldContainKey "custom.One"
            map shouldContainKey "custom.Two"
        }
    }
}
