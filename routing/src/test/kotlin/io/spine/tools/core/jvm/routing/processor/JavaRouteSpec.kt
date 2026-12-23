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

@file:Suppress(
    "ClassNameDiffersFromFileName" /* false positive in IDEA */,
    "MissingPackageInfo" /* don't need them for these tests. */
)

package io.spine.tools.core.jvm.routing.processor

import com.tschuchort.compiletesting.KotlinCompilation.ExitCode
import io.kotest.matchers.shouldBe
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * This test suite checks positive scenarios of the compilation of
 * the [Route][io.spine.server.route.Route] annotation in the Java code.
 *
 * For error scenarios, please see [JavaRouteErrorSpec].
 *
 * @see JavaRouteErrorSpec
 */
@OptIn(ExperimentalCompilerApi::class) // For `KotlinCompilation` and its results.
@DisplayName("`RouteProcessor` should handle routes in Java")
internal class JavaRouteSpec : RouteCompilationTest() {

    private val twoRoutes = javaFile("TwoRoutes", """
        
    package io.spine.given.devices;
    
    import io.spine.given.devices.events.StatusReported;    
    import io.spine.given.devices.events.DeviceRegistered;    
    import io.spine.server.projection.Projection;
    import io.spine.server.route.Route;
        
    class TwoRoutes extends Projection<DeviceId, DeviceStatus, DeviceStatus.Builder> {
    
        @Route
        static DeviceId route(StatusReported event) {
            return event.getDevice();
        }
        
        @Route
        static DeviceId route(DeviceRegistered event) {
            return event.getDevice();
        } 
    }
    """.trimIndent())

    @Test
    fun `handle two routes`() {
        compilation.apply {
            sources = listOf(twoRoutes)
        }
        val result = compilation.compileSilently()

        result.exitCode shouldBe ExitCode.OK
    }
}
