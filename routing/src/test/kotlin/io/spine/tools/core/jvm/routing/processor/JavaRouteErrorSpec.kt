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

import com.tschuchort.compiletesting.KotlinCompilation.ExitCode.COMPILATION_ERROR
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.spine.core.CommandContext
import io.spine.core.EventContext
import io.spine.server.aggregate.Aggregate
import io.spine.server.entity.Entity
import io.spine.server.procman.ProcessManager
import io.spine.server.projection.Projection
import io.spine.string.simply
import io.spine.tools.core.jvm.routing.processor.RouteSignature.Companion.routeRef
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * This test suite covers handling errors associated with misuse of
 * the [Route][io.spine.server.route.Route] annotation in the Java code.
 *
 * For tests of the positive scenarios please see [JavaRouteSpec].
 *
 * @see KotlinRouteErrorSpec
 */
@OptIn(ExperimentalCompilerApi::class) // For `KotlinCompilation` and its results.
@DisplayName("`RouteProcessor` should detect Java code errors")
internal class JavaRouteErrorSpec : RouteCompilationTest() {

    /*
     * Error: non-static method.
     */
    private val nonStatic = javaFile("NonStatic", """
        
    package io.spine.given.devices;
    
    import io.spine.given.devices.events.StatusReported;    
    import io.spine.server.projection.Projection;
    import io.spine.server.route.Route;
        
    class NonStatic extends Projection<DeviceId, DeviceStatus, DeviceStatus.Builder> {
        @Route
        DeviceId route(StatusReported event) {
            return event.getDevice();
        }
    }
    """.trimIndent())

    @Test
    fun `when a non-static method is annotated`() {
        compilation.apply {
            sources = listOf(nonStatic)
        }
        val result = compilation.compileSilently()

        result.exitCode shouldBe COMPILATION_ERROR
        result.messages.let {
            it shouldContain "The method `route()`"
            it shouldContain routeRef
            it shouldContain "must be `static`."
        }
    }

    /*
     * Error: no parameters.
     */
    private val noParameters = javaFile("NoParameters", """
        
    package io.spine.given.devices;
    
    import io.spine.given.devices.events.StatusReported;    
    import io.spine.server.projection.Projection;
    import io.spine.server.route.Route;
        
    class NoParameters extends Projection<DeviceId, DeviceStatus, DeviceStatus.Builder> {
        @Route
        static DeviceId route() {
            return DeviceId.generate();
        }
    }
    """.trimIndent())

    @Test
    fun `when no parameters are specified`() {
        compilation.apply {
            sources = listOf(noParameters)
        }
        val result = compilation.compileSilently()
        result.exitCode shouldBe COMPILATION_ERROR
        result.messages.let {
            it shouldContain "The method `route()`"
            it shouldContain routeRef
            it shouldContain "one or two parameters. Encountered: 0."
        }
    }

    /*
     * Error: too many parameters.
     */
    private val tooManyParameters = javaFile("TooManyParameters", """
        
    package io.spine.given.devices;
        
    import io.spine.core.EventContext;
    import io.spine.given.devices.events.StatusReported;    
    import io.spine.server.projection.Projection;
    import io.spine.server.route.Route;
        
    class TooManyParameters extends Projection<DeviceId, DeviceStatus, DeviceStatus.Builder> {
        @Route
        static DeviceId route(StatusReported event, EventContext context, Object other) {
            return event.getDevice();
        }
    }
    """.trimIndent())

    @Test
    fun `when too many parameters are specified`() {
        compilation.apply {
            sources = listOf(tooManyParameters)
        }
        val result = compilation.compileSilently()
        result.exitCode shouldBe COMPILATION_ERROR
        result.messages.let {
            it shouldContain "The method `route()`"
            it shouldContain routeRef
            it shouldContain "one or two parameters. Encountered: 3."
        }
    }

    /**
     * Error: the second parameter is [CommandContext] instead of [EventContext].
     */
    private val wrongSecondParameter = javaFile("WrongSecondParameter", """
    
    package io.spine.given.devices;
        
    import io.spine.core.CommandContext;
    import io.spine.given.devices.events.StatusReported;
    import io.spine.server.projection.Projection;
    import io.spine.server.route.Route;
        
    class WrongSecondParameter extends Projection<DeviceId, DeviceStatus, DeviceStatus.Builder> {
        @Route
        static DeviceId route(StatusReported event, CommandContext context) {
            return event.getDevice();
        }
    }
    """.trimIndent())

    @Test
    fun `when the second parameters is of incorrect type`() {
        compilation.apply {
            sources = listOf(wrongSecondParameter)
        }
        val result = compilation.compileSilently()
        result.exitCode shouldBe COMPILATION_ERROR
        result.messages.let {
            it shouldContain "The second parameter of the method `route()`"
            it shouldContain routeRef
            it shouldContain "must be `${simply<EventContext>()}`."
            it shouldContain "Encountered: `${simply<CommandContext>()}`."
        }
    }

    /**
     * Error: a routing function declared in a non-entity class.
     */
    private val nonEntityClass = javaFile("NonEntityClass", """
        
    package io.spine.given.devices;
        
    import io.spine.given.devices.events.StatusReported;    
    import io.spine.server.event.AbstractEventReactor;
    import io.spine.server.route.Route;
    
    /**
     * This inheritance does not make any sense. 
     * 
     * <p>We just want to have a class which extends another class explicitly.
     */
    class NonEntityClass extends AbstractEventReactor {
        @Route
        static DeviceId route(StatusReported event) {
            return event.getDevice();
        }
    }
    """.trimIndent())

    @Test
    fun `when a function declared in a non-entity class`() {
        compilation.apply {
            sources = listOf(nonEntityClass)
        }
        val result = compilation.compileSilently()
        result.exitCode shouldBe COMPILATION_ERROR
        result.messages.let {
            it shouldContain "The declaring class of the method `route()`"
            it shouldContain routeRef
            it shouldContain " must implement the `${Entity::class.java.canonicalName}` interface."
        }
    }

    /**
     * Error: Command route method declared in a projection class.
     */
    private val wrongSignalRouted = javaFile("WrongSignalRouted", """
    
    package io.spine.given.devices;
        
    import io.spine.core.CommandContext;
    import io.spine.given.devices.commands.RegisterDevice;
    import io.spine.server.projection.Projection;
    import io.spine.server.route.Route;
        
    class WrongSignalRouted extends Projection<DeviceId, DeviceStatus, DeviceStatus.Builder> {
        
        @Route
        static DeviceId route(RegisterDevice command, CommandContext context) {
            // Commands are automatically routed by the first message field.
            // We add this method with meaningless routing just to cause the error.
            return command.getDevice();
        }
    }
    """.trimIndent())

    @Test
    fun `when a command routing declared in a non-applicable class`() {
        compilation.apply {
            sources = listOf(wrongSignalRouted)
        }
        val result = compilation.compileSilently()
        result.exitCode shouldBe COMPILATION_ERROR
        result.messages.let {
            it shouldContain "A command routing function can be declared in a class derived"
            it shouldContain simply<Aggregate<*, *, *>>()
            it shouldContain simply<ProcessManager<*, *, *>>()
            it shouldContain " Encountered: `${Projection::class.java.canonicalName}`."
        }
    }
}

