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

package io.spine.tools.core.jvm.routing.processor

import com.tschuchort.compiletesting.KotlinCompilation.ExitCode.OK
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import io.spine.tools.core.jvm.routing.processor.Qualifier.Companion.errorMsgPrefix
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCompilerApi::class) // For `KotlinCompilation` and its results.
@DisplayName("`Qualifier` in Kotlin should")
internal class QualifierKotlinSpec : RouteCompilationTest() {

    private val multicastEventRoute = kotlinFile("MulticastEventRoute", """

    package io.spine.given.devices
    
    import io.spine.given.devices.events.StatusReported
    import io.spine.server.projection.Projection
    import io.spine.server.route.Route

    class MulticastEventRoute : Projection<DeviceId, DeviceStatus, DeviceStatus.Builder>() {
    
        companion object {
                    
           /**
            * The routing function accepting the event class and
            * returning a set of IDs.   
            */
            @Route
            fun route(e: StatusReported) = setOf(e.getDevice())
        }
    }
    """.trimIndent())

    @Test
    fun `detect multi-cast event routes`() {
        compilation.sources = listOf(multicastEventRoute)

        val result = compilation.compileSilently()

        result.exitCode shouldBe OK
        result.messages shouldNotContain errorMsgPrefix
    }

    private val singleCastEventRoute = kotlinFile("SingleCastEventRoute", """

    package io.spine.given.devices
    
    import io.spine.given.devices.events.StatusReported
    import io.spine.server.projection.Projection
    import io.spine.server.route.Route

    class SingleCastEventRoute : Projection<DeviceId, DeviceStatus, DeviceStatus.Builder>() {
    
        companion object {
                    
           /**
            * The routing function accepting the event class and
            * returning single ID.   
            */
            @Route
            fun route(e: StatusReported) = e.getDevice()
        }
    }
    """.trimIndent())

    @Test
    fun `detect single-cast routing function`() {
        compilation.sources = listOf(singleCastEventRoute)

        val result = compilation.compileSilently()

        result.exitCode shouldBe OK
        result.messages shouldNotContain errorMsgPrefix
    }
}
