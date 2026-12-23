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

package io.spine.tools.core.jvm.routing.tests

import io.kotest.matchers.shouldBe
import io.spine.given.home.Device
import io.spine.given.home.DeviceAggregate
import io.spine.given.home.DeviceId
import io.spine.given.home.RoomId
import io.spine.given.home.State
import io.spine.given.home.commands.addDevice
import io.spine.given.home.commands.setState
import io.spine.given.home.homeAutomation
import io.spine.testing.server.blackbox.BlackBox
import io.spine.testing.server.blackbox.assertEntity
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Generated `CommandRoutingSetup` should")
internal class CommandRoutingSetupITest {

    @Suppress("DEPRECATION") // Simulate legacy proto API to support.
    @Test
    fun `apply generated routes`() {
        BlackBox.from(homeAutomation()).use { context ->
            val l1 = DeviceId.generate()

            context.receivesCommand(
                addDevice {
                    device = l1
                    name = "First Lamp"
                }
            )

            // The first command is handled using the standard routing
            // via the first command field.
            var lamp = context.readState(l1)
            lamp.state shouldBe State.OFF

            context.receivesCommand(
                setState {
                    room = RoomId.generate()
                    device = l1
                    state = State.ON
                }
            )

            // The command was handled via custom routing declared in the class.
            lamp = context.readState(l1)
            lamp.state shouldBe State.ON
        }
    }
}

/**
 * Reads the state of the [DeviceAggregate] with the given ID.
 */
private fun BlackBox.readState(id: DeviceId) =
    assertEntity<DeviceAggregate, DeviceId>(id).actual()?.state() as Device
