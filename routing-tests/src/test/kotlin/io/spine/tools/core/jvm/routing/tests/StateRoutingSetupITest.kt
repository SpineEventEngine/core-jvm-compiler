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
import io.spine.given.home.Home
import io.spine.given.home.HomeProjection
import io.spine.given.home.HomeProjection.Companion.SINGLETON_ID
import io.spine.given.home.RoomId
import io.spine.given.home.events.roomAdded
import io.spine.given.home.homeAutomation
import io.spine.testing.server.blackbox.BlackBox
import io.spine.testing.server.blackbox.assertEntity
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Generated `StateRoutingSetup` should")
internal class StateRoutingSetupITest {

    @Test
    fun `apply generated routes`() {
        BlackBox.from(homeAutomation()).use { context ->
            val r1 = RoomId.generate()
            val r2 = RoomId.generate()

            context.receivesEvent(
                roomAdded {
                    room = r1
                    name = "Living Room"
                }
            )
            context.receivesEvent(
                roomAdded {
                    room = r2
                    name = "Bedroom"
                }
            )

            val home = context.assertEntity<HomeProjection, String>(SINGLETON_ID)
                .actual()?.state() as Home

            // This means that two `Room` instances were routed by the routing
            // function directing all the updates to the singleton.
            home.roomList.map { it.name } shouldBe listOf("Living Room", "Bedroom")
        }
    }
}
