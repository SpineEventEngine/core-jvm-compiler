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

package io.spine.tools.core.jvm.receptor

import com.tschuchort.compiletesting.JvmCompilationResult
import com.tschuchort.compiletesting.KotlinCompilation
import com.tschuchort.compiletesting.KotlinCompilation.ExitCode.COMPILATION_ERROR
import com.tschuchort.compiletesting.KotlinCompilation.ExitCode.OK
import com.tschuchort.compiletesting.SourceFile
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.spine.logging.testing.ConsoleTap
import io.spine.tools.core.jvm.routing.processor.compileSilently
import io.spine.tools.core.jvm.routing.processor.javaFile
import io.spine.tools.core.jvm.routing.processor.kotlinFile
import io.spine.tools.core.jvm.routing.processor.newCompilation
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * Checks that [SubscribeProcessor] rejects functions annotated with
 * [Subscribe][io.spine.core.Subscribe] in process managers and aggregates, and only there.
 *
 * The tests use types from the Protobuf code generated for the `given.devices` proto package.
 */
@OptIn(ExperimentalCompilerApi::class)
@DisplayName("`SubscribeProcessor` should")
internal class SubscribeProcessorSpec {

    companion object {

        /**
         * Suppresses excessive console output produced by [KotlinCompilation.compile].
         *
         * @see compileSilently
         */
        @BeforeAll
        @JvmStatic
        fun redirectStreams() {
            ConsoleTap.install()
        }

        /**
         * The reference to `@Subscribe` in the diagnostic messages.
         *
         * Spelled out rather than taken from [SubscribeProcessor], so that
         * the tests pin the text the developers see.
         */
        private const val SUBSCRIBE_REF = "`@Subscribe`"

        /**
         * The reference to `@React` in the diagnostic messages.
         */
        private const val REACT_REF = "`@React`"
    }

    private fun compile(
        vararg sources: SourceFile,
        withServer: Boolean = true
    ): JvmCompilationResult =
        newCompilation(SubscribeProcessorProvider(), withServer = withServer)
            .apply { this.sources = sources.toList() }
            .compileSilently()

    @Nested inner class
    `report an error for a subscriber` {

        @Test
        fun `method of a Java process manager`() {
            val result = compile(javaFile("InspectionProcess", """
                package io.spine.given.devices;

                import io.spine.core.Subscribe;
                import io.spine.given.devices.events.StatusReported;
                import io.spine.server.procman.ProcessManager;

                class InspectionProcess
                        extends ProcessManager<DeviceId, Inspection, Inspection.Builder> {

                    @Subscribe
                    void on(StatusReported event) {
                    }
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContain "The method `on()` annotated with $SUBSCRIBE_REF"
                it shouldContain "process manager class `io.spine.given.devices.InspectionProcess`"
                it shouldContain "Process managers do not subscribe to events"
                it shouldContain "so the method would never be called"
                it shouldContain "Please use $REACT_REF to handle events in a process manager."
            }
        }

        @Test
        fun `function of a Kotlin process manager`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @Subscribe
                    fun on(event: StatusReported) = Unit
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContain "The function `on()` annotated with $SUBSCRIBE_REF"
                it shouldContain "process manager class `io.spine.given.devices.InspectionProcess`"
                it shouldContain "so the function would never be called"
                it shouldContain "Please use $REACT_REF"
            }
        }

        @Test
        fun `function of an indirect subclass of a process manager`() {
            val result = compile(kotlinFile("ScheduledInspection", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.procman.ProcessManager

                abstract class AbstractInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>()

                class ScheduledInspection : AbstractInspection() {

                    @Subscribe
                    fun on(event: StatusReported) = Unit
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContain
                    "process manager class `io.spine.given.devices.ScheduledInspection`"
        }

        @Test
        fun `function of a generic process manager`() {
            val result = compile(kotlinFile("AbstractInspection", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.procman.ProcessManager

                abstract class AbstractInspection<T> :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @Subscribe
                    fun on(event: StatusReported) = Unit
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContain
                    "process manager class `io.spine.given.devices.AbstractInspection`"
        }

        @Test
        fun `method of a Java aggregate`() {
            val result = compile(javaFile("DeviceAggregate", """
                package io.spine.given.devices;

                import io.spine.core.Subscribe;
                import io.spine.given.devices.events.StatusReported;
                import io.spine.server.aggregate.Aggregate;

                class DeviceAggregate extends Aggregate<DeviceId, Device, Device.Builder> {

                    @Subscribe
                    void on(StatusReported event) {
                    }
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContain "The method `on()` annotated with $SUBSCRIBE_REF"
                it shouldContain "aggregate class `io.spine.given.devices.DeviceAggregate`"
                it shouldContain "Aggregates do not subscribe to events"
                it shouldContain "so the method would never be called"
                it shouldContain "Please use $REACT_REF to handle events in an aggregate."
            }
        }

        @Test
        fun `function of a Kotlin aggregate`() {
            val result = compile(kotlinFile("DeviceAggregate", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.aggregate.Aggregate

                class DeviceAggregate : Aggregate<DeviceId, Device, Device.Builder>() {

                    @Subscribe
                    fun on(event: StatusReported) = Unit
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContain "The function `on()` annotated with $SUBSCRIBE_REF"
                it shouldContain "aggregate class `io.spine.given.devices.DeviceAggregate`"
                it shouldContain "so the function would never be called"
            }
        }
    }

    @Test
    fun `report every subscriber of a process manager`() {
        val result = compile(kotlinFile("InspectionProcess", """
            package io.spine.given.devices

            import io.spine.core.Subscribe
            import io.spine.given.devices.events.DeviceRegistered
            import io.spine.given.devices.events.StatusReported
            import io.spine.server.procman.ProcessManager

            class InspectionProcess :
                ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                @Subscribe
                fun onRegistered(event: DeviceRegistered) = Unit

                @Subscribe
                fun onStatus(event: StatusReported) = Unit
            }
            """))

        result.exitCode shouldBe COMPILATION_ERROR
        result.messages.let {
            it shouldContain "The function `onRegistered()` annotated with $SUBSCRIBE_REF"
            it shouldContain "The function `onStatus()` annotated with $SUBSCRIBE_REF"
        }
    }

    @Nested inner class
    `accept a subscriber` {

        @Test
        fun `of a projection`() {
            val result = compile(kotlinFile("StatusProjection", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.projection.Projection

                class StatusProjection :
                    Projection<DeviceId, DeviceStatus, DeviceStatus.Builder>() {

                    @Subscribe
                    fun on(event: StatusReported) = Unit
                }
                """))

            withClue(result.messages) {
                result.exitCode shouldBe OK
            }
            result.messages shouldNotContain SUBSCRIBE_REF
        }

        @Test
        fun `of an event subscriber`() {
            val result = compile(javaFile("StatusWatcher", """
                package io.spine.given.devices;

                import io.spine.core.Subscribe;
                import io.spine.given.devices.events.StatusReported;
                import io.spine.server.event.AbstractSubscriber;

                class StatusWatcher extends AbstractSubscriber {

                    @Subscribe
                    void on(StatusReported event) {
                    }
                }
                """))

            withClue(result.messages) {
                result.exitCode shouldBe OK
            }
            result.messages shouldNotContain SUBSCRIBE_REF
        }
    }

    @Test
    fun `not report a subscriber whose class has an unresolved supertype`() {
        val result = compile(kotlinFile("UnknownInspection", """
            package io.spine.given.devices

            import io.spine.core.Subscribe
            import io.spine.given.devices.events.StatusReported

            class UnknownInspection : NotGeneratedProcess() {

                @Subscribe
                fun on(event: StatusReported) = Unit
            }
            """))

        result.exitCode shouldBe COMPILATION_ERROR
        result.messages.let {
            it shouldContain "NotGeneratedProcess"
            it shouldNotContain SUBSCRIBE_REF
            it shouldNotContain "Exception"
        }
    }

    @Test
    fun `skip the check if the server is not in the classpath`() {
        val result = compile(kotlinFile("StatusWatcher", """
            package io.spine.given.devices

            import io.spine.core.Subscribe
            import io.spine.given.devices.events.StatusReported

            class StatusWatcher {

                @Subscribe
                fun on(event: StatusReported) = Unit
            }
            """), withServer = false)

        withClue(result.messages) {
            result.exitCode shouldBe OK
        }
    }
}
