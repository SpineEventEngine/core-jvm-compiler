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

import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import io.spine.given.home.DeviceId
import io.spine.given.home.Room
import io.spine.given.home.RoomId
import io.spine.given.home.RoomProjection
import io.spine.given.home.events.deviceMoved
import io.spine.given.home.events.roomAdded
import io.spine.given.home.homeAutomation
import io.spine.testing.server.blackbox.BlackBox
import io.spine.testing.server.blackbox.assertEntity
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Generated `EventRoutingSetup` should")
internal class EventRoutingSetupITest {

    /**
     * This test verifies that routing functions declared in the [RoomProjection] class
     * effectively work because the state of the projection is expected after
     * the dispatched events.
     */
    @Test
    fun `apply generated routes`() {
        BlackBox.from(homeAutomation()).use { context ->
            val r1 = RoomId.generate()
            val lamp = DeviceId.generate()
            val n1 = "Living Room"
            
            context.receivesEvent(
                roomAdded {
                    room = r1
                    name = n1
                }
            )
            context.receivesEvent(
                deviceMoved {
                    device = lamp
                    room = r1
                }
            )

            val room = context.assertEntity<RoomProjection, RoomId>(r1).actual()?.state() as Room

            room.run {
                name shouldBe n1
                deviceList shouldContain lamp
            }
        }
    }
}
