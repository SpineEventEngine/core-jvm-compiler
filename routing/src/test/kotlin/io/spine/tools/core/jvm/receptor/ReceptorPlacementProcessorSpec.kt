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

import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.processing.SymbolProcessorEnvironment
import com.google.devtools.ksp.processing.SymbolProcessorProvider
import com.google.devtools.ksp.symbol.KSAnnotated
import com.tschuchort.compiletesting.JvmCompilationResult
import com.tschuchort.compiletesting.KotlinCompilation
import com.tschuchort.compiletesting.KotlinCompilation.ExitCode.COMPILATION_ERROR
import com.tschuchort.compiletesting.KotlinCompilation.ExitCode.OK
import com.tschuchort.compiletesting.SourceFile
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldContainOnlyOnce
import io.kotest.matchers.string.shouldNotContain
import io.spine.logging.testing.ConsoleTap
import io.spine.server.model.Receptors
import io.spine.tools.core.jvm.receptor.given.AbstractStatusReactor
import io.spine.tools.core.jvm.receptor.given.NestedBases
import io.spine.tools.core.jvm.routing.processor.classpathFile
import io.spine.tools.core.jvm.routing.processor.compileSilently
import io.spine.tools.core.jvm.routing.processor.javaFile
import io.spine.tools.core.jvm.routing.processor.kotlinFile
import io.spine.tools.core.jvm.routing.processor.newCompilation
import java.net.URLClassLoader
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * Checks that [ReceptorPlacementProcessor] rejects receptors placed where
 * the runtime never calls them, and only those.
 *
 * The texts of the diagnostics come from `MisplacedReceptorAnnotations` of the CoreJvm
 * server, followed by the sentence saying that the handler class would fail at runtime
 * with `MisplacedReceptorAnnotationError`. They are spelled out here, so that the tests
 * pin the text the developers see.
 *
 * The tests use types from the Protobuf code generated for the `given.devices` proto package.
 */
@OptIn(ExperimentalCompilerApi::class) // For `KotlinCompilation` and its results.
@DisplayName("`ReceptorPlacementProcessor` should")
internal class ReceptorPlacementProcessorSpec {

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

        private const val ASSIGN_REF = "`@Assign`"
        private const val COMMAND_REF = "`@Command`"
        private const val REACT_REF = "`@React`"
        private const val SUBSCRIBE_REF = "`@Subscribe`"

        /**
         * A fragment of the diagnostic about an inherited receptor,
         * common to all the cases in the tests.
         */
        private const val DECLARED_IN_SUPERTYPE = "is declared in a supertype of"

        /**
         * A fragment of the diagnostic about a receptor of an abstract class.
         */
        private const val IN_ABSTRACT_CLASS = "is declared in the abstract class"

        /**
         * A fragment of the diagnostic about a receptor of an interface.
         */
        private const val IN_INTERFACE = "is declared in the interface"

        /**
         * The package of the classes declared in the tests.
         */
        private const val PKG = "io.spine.given.devices"

        /**
         * The reference to the error that the runtime throws for a misplaced receptor.
         */
        private const val RUNTIME_ERROR = "`MisplacedReceptorAnnotationError`"
    }

    private fun compile(
        vararg sources: SourceFile,
        withServer: Boolean = true,
        provider: SymbolProcessorProvider = ReceptorPlacementProcessorProvider()
    ): JvmCompilationResult =
        newCompilation(provider, withServer = withServer)
            .apply { this.sources = sources.toList() }
            .compileSilently()

    /**
     * Creates the Java process managers of another package for the tests of
     * a package-private receptor overridden through a `public` override.
     *
     * `BaseInspection` declares a package-private `@React` method, and
     * `WideningInspection` of the same package overrides it with a `public` method
     * without the annotation. A class of another package cannot override the first
     * method directly, but it overrides it through the second one.
     */
    private fun wideningInspection(): Array<SourceFile> = arrayOf(
        SourceFile.java("io/spine/given/devices/base/BaseInspection.java", """
            package io.spine.given.devices.base;

            import io.spine.given.devices.DeviceId;
            import io.spine.given.devices.Inspection;
            import io.spine.given.devices.events.StatusReported;
            import io.spine.server.event.NoReaction;
            import io.spine.server.event.React;
            import io.spine.server.procman.ProcessManager;

            public class BaseInspection
                    extends ProcessManager<DeviceId, Inspection, Inspection.Builder> {

                @React
                NoReaction on(StatusReported event) {
                    return NoReaction.getDefaultInstance();
                }
            }
            """.trimIndent()),
        SourceFile.java("io/spine/given/devices/base/WideningInspection.java", """
            package io.spine.given.devices.base;

            import io.spine.given.devices.events.StatusReported;
            import io.spine.server.event.NoReaction;

            public abstract class WideningInspection extends BaseInspection {

                @Override
                public NoReaction on(StatusReported event) {
                    return NoReaction.getDefaultInstance();
                }
            }
            """.trimIndent())
    )

    private fun JvmCompilationResult.shouldCompile() {
        withClue(messages) {
            exitCode shouldBe OK
        }
    }

    @Nested inner class
    `report a receptor that the base class does not support` {

        @Test
        fun `in a Java process manager`() {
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
            result.messages shouldContain
                    "The method `$PKG.InspectionProcess.on(StatusReported)` is annotated" +
                    " with $SUBSCRIBE_REF, but process managers do not subscribe to events." +
                    " Please use $REACT_REF to handle events in a process manager." +
                    " Any process manager class with this method would fail at runtime" +
                    " with $RUNTIME_ERROR."
        }

        @Test
        fun `in a Kotlin process manager`() {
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
                it shouldContain "The function `$PKG.InspectionProcess.onRegistered(" +
                        "DeviceRegistered)` is annotated with $SUBSCRIBE_REF"
                it shouldContain "The function `$PKG.InspectionProcess.onStatus(" +
                        "StatusReported)` is annotated with $SUBSCRIBE_REF"
                it shouldContain "Any process manager class with this function would fail" +
                        " at runtime with $RUNTIME_ERROR."
            }
        }

        @Test
        fun `in a function hidden from Java`() {
            val result = compile(kotlinFile("HiddenInspectionProcess", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.DeviceRegistered
                import io.spine.server.procman.ProcessManager

                class HiddenInspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @JvmSynthetic
                    @Subscribe
                    fun onRegistered(event: DeviceRegistered) = Unit
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContain "The function `$PKG.HiddenInspectionProcess" +
                    ".onRegistered(DeviceRegistered)` is annotated with $SUBSCRIBE_REF"
        }

        @Test
        fun `in an indirect subclass of a process manager`() {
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
                    "`$PKG.ScheduledInspection.on(StatusReported)` is annotated with" +
                    " $SUBSCRIBE_REF, but process managers do not subscribe to events"
        }

        @Test
        fun `in an abstract generic process manager`() {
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
                    "`$PKG.AbstractInspection.on(StatusReported)` is annotated with" +
                    " $SUBSCRIBE_REF, but process managers do not subscribe to events"
        }

        @Test
        fun `in an interface implemented by a process manager`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.procman.ProcessManager

                interface StatusSubscriber {

                    @Subscribe
                    fun on(event: StatusReported) = Unit
                }

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>(),
                    StatusSubscriber
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContainOnlyOnce "is annotated with $SUBSCRIBE_REF"
                it shouldContain
                        "The function `$PKG.StatusSubscriber.on(StatusReported)` is annotated" +
                        " with $SUBSCRIBE_REF, but process managers do not subscribe to events." +
                        " Please use $REACT_REF to handle events in a process manager." +
                        " The process manager class `$PKG.InspectionProcess` would fail" +
                        " at runtime with $RUNTIME_ERROR."
            }
        }

        @Test
        fun `in an aggregate`() {
            val result = compile(javaFile("DeviceAggregate", """
                package io.spine.given.devices;

                import io.spine.core.Subscribe;
                import io.spine.given.devices.commands.ReportStatus;
                import io.spine.given.devices.events.StatusReported;
                import io.spine.server.aggregate.Aggregate;
                import io.spine.server.command.Command;

                class DeviceAggregate extends Aggregate<DeviceId, Device, Device.Builder> {

                    @Subscribe
                    void on(StatusReported event) {
                    }

                    @Command
                    void transform(ReportStatus command) {
                    }
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContain "The method `$PKG.DeviceAggregate.on(StatusReported)`" +
                        " is annotated with $SUBSCRIBE_REF, but aggregates do not subscribe" +
                        " to events." +
                        " Please use $REACT_REF to handle events in an aggregate."
                it shouldContain "The method `$PKG.DeviceAggregate.transform(ReportStatus)`" +
                        " is annotated with $COMMAND_REF, but aggregates do not generate" +
                        " commands."
            }
        }

        @Test
        fun `in a projection`() {
            val result = compile(kotlinFile("StatusProjection", """
                package io.spine.given.devices

                import io.spine.given.devices.commands.RegisterDevice
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.command.Assign
                import io.spine.server.command.Command
                import io.spine.server.event.React
                import io.spine.server.projection.Projection

                class StatusProjection :
                    Projection<DeviceId, DeviceStatus, DeviceStatus.Builder>() {

                    @React
                    fun react(event: StatusReported) = Unit

                    @Assign
                    fun assign(command: RegisterDevice) = Unit

                    @Command
                    fun command(event: StatusReported) = Unit
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContain "`$PKG.StatusProjection.react(StatusReported)` is annotated" +
                        " with $REACT_REF, but projections do not react to events." +
                        " Please use $SUBSCRIBE_REF to" +
                        " handle events in a projection."
                it shouldContain "`$PKG.StatusProjection.assign(RegisterDevice)` is annotated" +
                        " with $ASSIGN_REF, but projections are not command assignees"
                it shouldContain "`$PKG.StatusProjection.command(StatusReported)` is" +
                        " annotated with $COMMAND_REF, but projections do not generate commands"
            }
        }

        @Test
        fun `in an event reactor`() {
            val result = compile(kotlinFile("StatusReactor", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.commands.RegisterDevice
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.command.Assign
                import io.spine.server.command.Command
                import io.spine.server.event.AbstractEventReactor

                class StatusReactor : AbstractEventReactor() {

                    @Subscribe
                    fun subscribe(event: StatusReported) = Unit

                    @Assign
                    fun handle(command: RegisterDevice) = Unit

                    @Command
                    fun command(event: StatusReported) = Unit
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContain "`$PKG.StatusReactor.subscribe(StatusReported)` is annotated" +
                        " with $SUBSCRIBE_REF, but event reactors do not subscribe to events." +
                        " Please use $REACT_REF" +
                        " to handle events in an event reactor."
                it shouldContain "The function `$PKG.StatusReactor.handle(RegisterDevice)`" +
                        " is annotated with $ASSIGN_REF, but event reactors are not command" +
                        " assignees."
                it shouldContain "`$PKG.StatusReactor.command(StatusReported)` is annotated" +
                        " with $COMMAND_REF, but event reactors do not generate commands"
            }
        }

        @Test
        fun `in a subscriber`() {
            val result = compile(javaFile("StatusWatcher", """
                package io.spine.given.devices;

                import io.spine.given.devices.commands.RegisterDevice;
                import io.spine.given.devices.events.StatusReported;
                import io.spine.server.command.Assign;
                import io.spine.server.command.Command;
                import io.spine.server.event.AbstractSubscriber;
                import io.spine.server.event.React;

                class StatusWatcher extends AbstractSubscriber {

                    @React
                    void react(StatusReported event) {
                    }

                    @Assign
                    void assign(RegisterDevice command) {
                    }

                    @Command
                    void command(StatusReported event) {
                    }
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContain "The method `$PKG.StatusWatcher.react(StatusReported)` is" +
                        " annotated with $REACT_REF, but subscribers do not react to" +
                        " events. Please use" +
                        " $SUBSCRIBE_REF to handle events in a subscriber."
                it shouldContain "`$PKG.StatusWatcher.assign(RegisterDevice)` is annotated" +
                        " with $ASSIGN_REF, but subscribers are not command assignees"
                it shouldContain "`$PKG.StatusWatcher.command(StatusReported)` is annotated" +
                        " with $COMMAND_REF, but subscribers do not generate commands"
            }
        }

        @Test
        fun `in an assignee`() {
            val result = compile(kotlinFile("RegistrationAssignee", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.commands.RegisterDevice
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.command.AbstractAssignee
                import io.spine.server.command.Command
                import io.spine.server.event.React

                class RegistrationAssignee : AbstractAssignee() {

                    @Subscribe
                    fun subscribe(event: StatusReported) = Unit

                    @React
                    fun react(event: StatusReported) = Unit

                    @Command
                    fun command(command: RegisterDevice) = Unit
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContain "`$PKG.RegistrationAssignee.subscribe(StatusReported)` is" +
                        " annotated with $SUBSCRIBE_REF, but assignees do not" +
                        " subscribe to events."
                it shouldContain "`$PKG.RegistrationAssignee.react(StatusReported)` is" +
                        " annotated with $REACT_REF, but assignees do not react" +
                        " to events."
                it shouldContain "`$PKG.RegistrationAssignee.command(RegisterDevice)` is" +
                        " annotated with $COMMAND_REF, but assignees do not" +
                        " generate commands"
                it shouldContain "Any assignee class with this function would fail" +
                        " at runtime with $RUNTIME_ERROR."
                it shouldNotContain "to handle events in an assignee"
            }
        }

        @Test
        fun `in a commander`() {
            val result = compile(kotlinFile("StatusCommander", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.commands.RegisterDevice
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.command.AbstractCommander
                import io.spine.server.command.Assign
                import io.spine.server.event.React

                class StatusCommander : AbstractCommander() {

                    @Subscribe
                    fun subscribe(event: StatusReported) = Unit

                    @React
                    fun react(event: StatusReported) = Unit

                    @Assign
                    fun assign(command: RegisterDevice) = Unit
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContain "`$PKG.StatusCommander.subscribe(StatusReported)` is" +
                        " annotated with $SUBSCRIBE_REF, but commanders do not subscribe" +
                        " to events." +
                        " Please use $COMMAND_REF to handle events in a commander."
                it shouldContain "`$PKG.StatusCommander.react(StatusReported)` is" +
                        " annotated with $REACT_REF, but commanders do not react to events"
                it shouldContain "`$PKG.StatusCommander.assign(RegisterDevice)` is" +
                        " annotated with $ASSIGN_REF, but commanders are not command" +
                        " assignees." +
                        " Please use $COMMAND_REF to handle commands in a commander."
            }
        }
    }

    @Test
    fun `accept the receptors that the base classes support`() {
        val result = compile(kotlinFile("Handlers", """
            package io.spine.given.devices

            import io.spine.core.Subscribe
            import io.spine.given.devices.commands.RegisterDevice
            import io.spine.given.devices.commands.ReportStatus
            import io.spine.given.devices.events.DeviceRegistered
            import io.spine.given.devices.events.StatusReported
            import io.spine.server.aggregate.Aggregate
            import io.spine.server.command.AbstractAssignee
            import io.spine.server.command.AbstractCommander
            import io.spine.server.command.Assign
            import io.spine.server.command.Command
            import io.spine.server.command.DoNothing
            import io.spine.server.event.AbstractEventReactor
            import io.spine.server.event.AbstractSubscriber
            import io.spine.server.event.NoReaction
            import io.spine.server.event.React
            import io.spine.server.procman.ProcessManager
            import io.spine.server.projection.Projection

            class InspectionProcess :
                ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                @Assign
                fun handle(command: RegisterDevice): DeviceRegistered =
                    DeviceRegistered.getDefaultInstance()

                @React
                fun on(event: StatusReported): NoReaction = NoReaction.getDefaultInstance()

                @Command
                fun transform(command: ReportStatus): RegisterDevice =
                    RegisterDevice.getDefaultInstance()
            }

            class DeviceAggregate : Aggregate<DeviceId, Device, Device.Builder>() {

                @Assign
                fun handle(command: RegisterDevice): DeviceRegistered =
                    DeviceRegistered.getDefaultInstance()

                @React
                fun on(event: StatusReported): NoReaction = NoReaction.getDefaultInstance()
            }

            class StatusProjection :
                Projection<DeviceId, DeviceStatus, DeviceStatus.Builder>() {

                @Subscribe
                fun on(event: StatusReported) = Unit
            }

            class StatusReactor : AbstractEventReactor() {

                @React
                fun on(event: StatusReported): NoReaction = NoReaction.getDefaultInstance()
            }

            class StatusWatcher : AbstractSubscriber() {

                @Subscribe
                fun on(event: StatusReported) = Unit
            }

            class RegistrationAssignee : AbstractAssignee() {

                @Assign
                fun handle(command: RegisterDevice): DeviceRegistered =
                    DeviceRegistered.getDefaultInstance()
            }

            class StatusCommander : AbstractCommander() {

                @Command
                fun on(event: StatusReported): DoNothing = DoNothing.getDefaultInstance()
            }
            """))

        result.shouldCompile()
    }

    @Test
    fun `accept receptor annotations in a class that is not a handler`() {
        val result = compile(kotlinFile("Helper", """
            package io.spine.given.devices

            import io.spine.core.Subscribe
            import io.spine.given.devices.commands.RegisterDevice
            import io.spine.given.devices.events.StatusReported
            import io.spine.server.command.Assign
            import io.spine.server.event.React

            class Helper {

                @Subscribe
                fun subscribe(event: StatusReported) = Unit

                @React
                fun react(event: StatusReported) = Unit

                @Assign
                fun assign(command: RegisterDevice) = Unit
            }
            """))

        result.shouldCompile()
    }

    @Test
    fun `accept a receptor annotation on a top-level function`() {
        val result = compile(kotlinFile("StatusFunctions", """
            package io.spine.given.devices

            import io.spine.core.Subscribe
            import io.spine.given.devices.events.StatusReported

            @Subscribe
            fun on(event: StatusReported) = Unit
            """))

        result.shouldCompile()
    }

    @Nested inner class
    `report an inherited receptor` {

        @Test
        fun `of a Kotlin process manager`() {
            val result = compile(kotlinFile("ScheduledInspection", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                open class BaseInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @React
                    fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }

                class ScheduledInspection : BaseInspection()
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContain
                    "The function `$PKG.BaseInspection.on(StatusReported)` is annotated with" +
                    " $REACT_REF, but it is declared in a supertype of" +
                    " `$PKG.ScheduledInspection`, and only the receptors declared in the" +
                    " class itself are called. Override the function in" +
                    " `$PKG.ScheduledInspection`, or move it there if it cannot be" +
                    " overridden, and annotate it with $REACT_REF." +
                    " The process manager class `$PKG.ScheduledInspection` would fail" +
                    " at runtime with $RUNTIME_ERROR."
        }

        @Test
        fun `overridden without the annotation`() {
            val result = compile(kotlinFile("ScheduledInspection", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                open class BaseInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @React
                    open fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }

                class ScheduledInspection : BaseInspection() {

                    override fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContain "`$PKG.BaseInspection.on(StatusReported)` is" +
                    " annotated with $REACT_REF, but it $DECLARED_IN_SUPERTYPE" +
                    " `$PKG.ScheduledInspection`"
        }

        @Test
        fun `hidden by an overload with a narrower parameter`() {
            val result = compile(kotlinFile("ScheduledInspection", """
                package io.spine.given.devices

                import io.spine.base.EventMessage
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                open class BaseInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @React
                    open fun on(event: EventMessage): NoReaction =
                        NoReaction.getDefaultInstance()
                }

                class ScheduledInspection : BaseInspection() {

                    @React
                    fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContain "`$PKG.BaseInspection.on(EventMessage)` is" +
                    " annotated with $REACT_REF, but it $DECLARED_IN_SUPERTYPE" +
                    " `$PKG.ScheduledInspection`"
        }

        @Test
        fun `with an overload of it overridden instead`() {
            val result = compile(kotlinFile("ScheduledInspection", """
                package io.spine.given.devices

                import io.spine.given.devices.commands.ReportStatus
                import io.spine.given.devices.events.DeviceRegistered
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                open class BaseInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @React
                    fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }

                open class DeviceInspection : BaseInspection() {

                    open fun on(event: DeviceRegistered): NoReaction =
                        NoReaction.getDefaultInstance()

                    open fun on(command: ReportStatus) = Unit
                }

                class ScheduledInspection : DeviceInspection() {

                    @React
                    override fun on(event: DeviceRegistered): NoReaction =
                        NoReaction.getDefaultInstance()
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContain "`$PKG.BaseInspection.on(StatusReported)` is" +
                    " annotated with $REACT_REF, but it $DECLARED_IN_SUPERTYPE" +
                    " `$PKG.ScheduledInspection`"
        }

        @Test
        fun `of a superclass listed after an interface`() {
            val result = compile(kotlinFile("ScheduledInspection", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                interface Scheduled

                open class BaseInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @React
                    fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }

                class ScheduledInspection : Scheduled, BaseInspection()
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContain "`$PKG.BaseInspection.on(StatusReported)` is" +
                    " annotated with $REACT_REF, but it $DECLARED_IN_SUPERTYPE" +
                    " `$PKG.ScheduledInspection`"
        }

        @Test
        fun `of a superclass referenced via a type alias`() {
            val result = compile(kotlinFile("ScheduledInspection", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                open class BaseInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @React
                    fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }

                typealias InspectionBase = BaseInspection

                class ScheduledInspection : InspectionBase()
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContain "`$PKG.BaseInspection.on(StatusReported)` is" +
                    " annotated with $REACT_REF, but it $DECLARED_IN_SUPERTYPE" +
                    " `$PKG.ScheduledInspection`"
        }

        @Test
        fun `annotated via a type alias`() {
            val result = compile(kotlinFile("ScheduledInspection", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                typealias OnEvent = React

                open class BaseInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @OnEvent
                    fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }

                class ScheduledInspection : BaseInspection()
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContain "`$PKG.BaseInspection.on(StatusReported)` is" +
                    " annotated with $REACT_REF, but it $DECLARED_IN_SUPERTYPE" +
                    " `$PKG.ScheduledInspection`"
        }

        @Test
        fun `of a nested class`() {
            val result = compile(kotlinFile("Inspections", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class Inspections {

                    open class BaseInspection :
                        ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                        @React
                        fun on(event: StatusReported): NoReaction =
                            NoReaction.getDefaultInstance()
                    }

                    class ScheduledInspection : BaseInspection()
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContain
                    "$DECLARED_IN_SUPERTYPE `$PKG.Inspections.ScheduledInspection`"
        }

        @Test
        fun `of an object`() {
            val result = compile(kotlinFile("StatusReactor", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.AbstractEventReactor
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React

                open class BaseReactor : AbstractEventReactor() {

                    @React
                    fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }

                object StatusReactor : BaseReactor()
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContain "`$PKG.BaseReactor.on(StatusReported)` is" +
                    " annotated with $REACT_REF, but it $DECLARED_IN_SUPERTYPE" +
                    " `$PKG.StatusReactor`"
        }

        @Test
        fun `of a concrete Java sealed class`() {
            val result = compile(javaFile("Inspections", """
                package io.spine.given.devices;

                import io.spine.given.devices.events.StatusReported;
                import io.spine.server.event.NoReaction;
                import io.spine.server.event.React;
                import io.spine.server.procman.ProcessManager;

                class BaseInspection
                        extends ProcessManager<DeviceId, Inspection, Inspection.Builder> {

                    @React
                    NoReaction on(StatusReported event) {
                        return NoReaction.getDefaultInstance();
                    }
                }

                sealed class ScheduledInspection extends BaseInspection {
                }

                final class DailyInspection extends ScheduledInspection {
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContain "The method `$PKG.BaseInspection.on(StatusReported)`" +
                    " is annotated with $REACT_REF, but it $DECLARED_IN_SUPERTYPE" +
                    " `$PKG.ScheduledInspection`"
        }

        @Test
        fun `whose closer override carries another annotation`() {
            val result = compile(kotlinFile("DailyInspection", """
                package io.spine.given.devices

                import com.google.protobuf.Message
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.command.Command
                import io.spine.server.command.DoNothing
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                open class BaseInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @React
                    open fun on(event: StatusReported): Message =
                        NoReaction.getDefaultInstance()
                }

                open class ScheduledInspection : BaseInspection() {

                    @Command
                    override fun on(event: StatusReported): DoNothing =
                        DoNothing.getDefaultInstance()
                }

                class DailyInspection : ScheduledInspection() {

                    @Command
                    override fun on(event: StatusReported): DoNothing =
                        DoNothing.getDefaultInstance()
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            // Each of the concrete classes inherits the receptor.
            result.messages shouldContainOnlyOnce "`$PKG.BaseInspection.on(StatusReported)` is" +
                    " annotated with $REACT_REF, but it $DECLARED_IN_SUPERTYPE" +
                    " `$PKG.DailyInspection`"
        }

        @Test
        fun `declared private in a Java superclass`() {
            val result = compile(javaFile("Inspections", """
                package io.spine.given.devices;

                import io.spine.given.devices.events.StatusReported;
                import io.spine.server.event.NoReaction;
                import io.spine.server.event.React;
                import io.spine.server.procman.ProcessManager;

                class BaseInspection
                        extends ProcessManager<DeviceId, Inspection, Inspection.Builder> {

                    @React
                    private NoReaction on(StatusReported event) {
                        return NoReaction.getDefaultInstance();
                    }
                }

                class ScheduledInspection extends BaseInspection {
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContain "The method `$PKG.BaseInspection.on(StatusReported)`" +
                    " is annotated with $REACT_REF, but it $DECLARED_IN_SUPERTYPE" +
                    " `$PKG.ScheduledInspection`"
        }

        @Test
        fun `declared package-private in a Java superclass of another package`() {
            val base = SourceFile.java("io/spine/given/devices/base/BaseInspection.java", """
                package io.spine.given.devices.base;

                import io.spine.given.devices.DeviceId;
                import io.spine.given.devices.Inspection;
                import io.spine.given.devices.events.StatusReported;
                import io.spine.server.event.NoReaction;
                import io.spine.server.event.React;
                import io.spine.server.procman.ProcessManager;

                public class BaseInspection
                        extends ProcessManager<DeviceId, Inspection, Inspection.Builder> {

                    @React
                    NoReaction on(StatusReported event) {
                        return NoReaction.getDefaultInstance();
                    }
                }
                """.trimIndent())
            val result = compile(base, javaFile("ScheduledInspection", """
                package io.spine.given.devices;

                import io.spine.given.devices.base.BaseInspection;
                import io.spine.given.devices.events.StatusReported;
                import io.spine.server.event.NoReaction;
                import io.spine.server.event.React;

                class ScheduledInspection extends BaseInspection {

                    @React
                    NoReaction on(StatusReported event) {
                        return NoReaction.getDefaultInstance();
                    }
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContain
                    "The method `$PKG.base.BaseInspection.on(StatusReported)` is annotated" +
                    " with $REACT_REF, but it $DECLARED_IN_SUPERTYPE `$PKG.ScheduledInspection`"
        }

        @Test
        fun `declared package-private and overridden through a public override without it`() {
            val result = compile(*wideningInspection(), kotlinFile("ScheduledInspection", """
                package io.spine.given.devices

                import io.spine.given.devices.base.WideningInspection
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction

                class ScheduledInspection : WideningInspection() {

                    override fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContain
                    "The method `$PKG.base.BaseInspection.on(StatusReported)` is annotated" +
                    " with $REACT_REF, but it $DECLARED_IN_SUPERTYPE `$PKG.ScheduledInspection`"
        }

        @Test
        fun `once for a method overridden in an intermediate class`() {
            val result = compile(kotlinFile("DailyInspection", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                open class BaseInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @React
                    open fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }

                open class ScheduledInspection : BaseInspection() {

                    @React
                    override fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }

                class DailyInspection : ScheduledInspection()
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContainOnlyOnce DECLARED_IN_SUPERTYPE
                it shouldContain "`$PKG.ScheduledInspection.on(StatusReported)` is annotated" +
                        " with $REACT_REF, but it $DECLARED_IN_SUPERTYPE" +
                        " `$PKG.DailyInspection`"
            }
        }
    }

    @Nested inner class
    `report a receptor of an abstract type` {

        /**
         * The advice that the runtime gives for a receptor of an abstract type
         * annotated with `@React`, in Kotlin.
         */
        private val reactAdvice = " and only the receptors declared in a concrete handler" +
                " class are called. Please move the receptor to the concrete class, or, if" +
                " the subclasses override the function, mark it with" +
                " `@ContractFor(handler = React::class)` instead of $REACT_REF and annotate" +
                " the overrides with $REACT_REF."

        @Test
        fun `of an abstract class, at the function, even if it is overridden`() {
            val result = compile(kotlinFile("ScheduledInspection", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                abstract class BaseInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @React
                    open fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }

                class ScheduledInspection : BaseInspection() {

                    @React
                    override fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce
                    "The function `$PKG.BaseInspection.on(StatusReported)` is annotated with" +
                    " $REACT_REF, but it $IN_ABSTRACT_CLASS `$PKG.BaseInspection`," +
                    reactAdvice + " Any process manager class with this function would" +
                    " fail at runtime with $RUNTIME_ERROR."
        }

        @Test
        fun `of an abstract class with no concrete subclass`() {
            val result = compile(kotlinFile("ScheduledInspection", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                abstract class BaseInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @React
                    fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }

                abstract class ScheduledInspection : BaseInspection()
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce "`$PKG.BaseInspection.on(StatusReported)` is" +
                    " annotated with $REACT_REF, but it $IN_ABSTRACT_CLASS `$PKG.BaseInspection`"
        }

        @Test
        fun `of a sealed class`() {
            val result = compile(kotlinFile("ScheduledInspection", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                sealed class ScheduledInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @React
                    fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }

                class DailyInspection : ScheduledInspection()
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce "`$PKG.ScheduledInspection.on(StatusReported)`" +
                    " is annotated with $REACT_REF, but it $IN_ABSTRACT_CLASS" +
                    " `$PKG.ScheduledInspection`"
        }

        @Test
        fun `of an abstract class of a library, at the class`() {
            val result = newCompilation(ReceptorPlacementProcessorProvider()).apply {
                classpaths = classpaths + AbstractStatusReactor::class.java.classpathFile()
                sources = listOf(kotlinFile("StatusWatcher", """
                    package io.spine.given.devices

                    import io.spine.server.event.NoReaction
                    import io.spine.server.event.React
                    import io.spine.tools.core.jvm.receptor.given.AbstractStatusReactor

                    class StatusWatcher : AbstractStatusReactor() {

                        @React
                        override fun on(event: NoReaction): NoReaction = event
                    }
                    """))
            }.compileSilently()

            val library = AbstractStatusReactor::class.java.name
            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce
                    "The function `$library.on(NoReaction)` is annotated with $REACT_REF," +
                    " but it $IN_ABSTRACT_CLASS `$library`," + reactAdvice +
                    " The event reactor class `$PKG.StatusWatcher` would fail at runtime" +
                    " with $RUNTIME_ERROR."
        }

        @Test
        fun `of an interface, at the class`() {
            val result = compile(kotlinFile("ScheduledInspection", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                interface StatusReactor {

                    @React
                    fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }

                class ScheduledInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>(),
                    StatusReactor
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce
                    "The function `$PKG.StatusReactor.on(StatusReported)` is annotated with" +
                    " $REACT_REF, but it $IN_INTERFACE `$PKG.StatusReactor`," + reactAdvice +
                    " The process manager class `$PKG.ScheduledInspection` would fail" +
                    " at runtime with $RUNTIME_ERROR."
        }

        @Test
        fun `of a superinterface`() {
            val result = compile(kotlinFile("ScheduledInspection", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                interface StatusReactor {

                    @React
                    fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }

                interface InspectionReactor : StatusReactor

                class ScheduledInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>(),
                    InspectionReactor
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce "`$PKG.StatusReactor.on(StatusReported)` is" +
                    " annotated with $REACT_REF, but it $IN_INTERFACE `$PKG.StatusReactor`"
        }

        @Test
        fun `of an interface implemented by a superclass`() {
            val result = compile(kotlinFile("ScheduledInspection", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                interface StatusReactor {

                    @React
                    fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }

                abstract class BaseInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>(),
                    StatusReactor

                class ScheduledInspection : BaseInspection()
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce "`$PKG.StatusReactor.on(StatusReported)` is" +
                    " annotated with $REACT_REF, but it $IN_INTERFACE `$PKG.StatusReactor`"
        }

        @Test
        fun `of a generic interface, even if it is overridden`() {
            val result = compile(kotlinFile("ScheduledInspection", """
                package io.spine.given.devices

                import io.spine.base.EventMessage
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                interface Reactor<E : EventMessage> {

                    @React
                    fun on(event: E): NoReaction
                }

                class ScheduledInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>(),
                    Reactor<StatusReported> {

                    @React
                    override fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce "`$PKG.Reactor.on(E)` is annotated with" +
                    " $REACT_REF, but it $IN_INTERFACE `$PKG.Reactor`"
        }

        @Test
        fun `of an interface, besides a receptor inherited from a superclass`() {
            val result = compile(kotlinFile("ScheduledInspection", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                interface StatusReactor {

                    @React
                    fun on(event: StatusReported): NoReaction
                }

                open class BaseInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>(),
                    StatusReactor {

                    @React
                    override fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }

                class ScheduledInspection : BaseInspection()
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                // Both concrete classes implement the interface.
                it shouldContain "`$PKG.StatusReactor.on(StatusReported)` is annotated" +
                        " with $REACT_REF, but it $IN_INTERFACE `$PKG.StatusReactor`"
                it shouldContainOnlyOnce DECLARED_IN_SUPERTYPE
                it shouldContain "`$PKG.BaseInspection.on(StatusReported)` is annotated" +
                        " with $REACT_REF, but it $DECLARED_IN_SUPERTYPE" +
                        " `$PKG.ScheduledInspection`"
            }
        }
    }

    @Nested inner class
    `accept an inherited receptor` {

        @Test
        fun `overridden with the same annotation`() {
            val result = compile(kotlinFile("ScheduledInspection", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                open class BaseInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @React
                    open fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }

                class ScheduledInspection : BaseInspection() {

                    @React
                    override fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }
                """))

            result.shouldCompile()
        }

        @Test
        fun `overridden with a function hidden from Java`() {
            val result = compile(kotlinFile("HiddenScheduledInspection", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                open class BaseInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @React
                    open fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }

                class HiddenScheduledInspection : BaseInspection() {

                    @JvmSynthetic
                    @React
                    override fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }
                """))

            result.shouldCompile()
        }

        @Test
        fun `declared package-private and overridden in a Java class of the package`() {
            val result = compile(javaFile("Inspections", """
                package io.spine.given.devices;

                import io.spine.given.devices.events.StatusReported;
                import io.spine.server.event.NoReaction;
                import io.spine.server.event.React;
                import io.spine.server.procman.ProcessManager;

                class BaseInspection
                        extends ProcessManager<DeviceId, Inspection, Inspection.Builder> {

                    @React
                    NoReaction on(StatusReported event) {
                        return NoReaction.getDefaultInstance();
                    }
                }

                class ScheduledInspection extends BaseInspection {

                    @React
                    @Override
                    NoReaction on(StatusReported event) {
                        return NoReaction.getDefaultInstance();
                    }
                }
                """))

            result.shouldCompile()
        }

        @Test
        fun `declared package-private and overridden through a public override of the package`() {
            val result = compile(*wideningInspection(), kotlinFile("ScheduledInspection", """
                package io.spine.given.devices

                import io.spine.given.devices.base.WideningInspection
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React

                class ScheduledInspection : WideningInspection() {

                    @React
                    override fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }
                """))

            result.shouldCompile()
        }

        @Test
        fun `declared as a contract`() {
            val result = compile(kotlinFile("ScheduledInspection", """
                package io.spine.given.devices

                import io.spine.core.ContractFor
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                abstract class BaseInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @ContractFor(handler = React::class)
                    protected abstract fun on(event: StatusReported): NoReaction
                }

                class ScheduledInspection : BaseInspection() {

                    @React
                    override fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }
                """))

            result.shouldCompile()
        }

        @Test
        fun `not of a library contract overridden without the annotation`() {
            val result = compile(kotlinFile("RegistrationAssignee", """
                package io.spine.given.devices

                import io.spine.base.EventMessage
                import io.spine.given.devices.commands.RegisterDevice
                import io.spine.server.command.SingleCommandAssignee

                class RegistrationAssignee : SingleCommandAssignee<RegisterDevice>() {

                    override fun handle(command: RegisterDevice): Iterable<EventMessage> =
                        listOf()
                }
                """))

            result.shouldCompile()
        }

        @Test
        fun `of a library superclass overridden with the annotation`() {
            val result = compile(kotlinFile("RegistrationAssignee", """
                package io.spine.given.devices

                import io.spine.base.EventMessage
                import io.spine.given.devices.commands.RegisterDevice
                import io.spine.server.command.Assign
                import io.spine.server.command.SingleCommandAssignee

                class RegistrationAssignee : SingleCommandAssignee<RegisterDevice>() {

                    @Assign
                    override fun handle(command: RegisterDevice): Iterable<EventMessage> =
                        listOf()
                }
                """))

            result.shouldCompile()
        }

        @Test
        fun `overridden with the annotation imported under an alias`() {
            val result = compile(kotlinFile("ScheduledInspection", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React as OnEvent
                import io.spine.server.procman.ProcessManager

                open class BaseInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @OnEvent
                    open fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }

                class ScheduledInspection : BaseInspection() {

                    @OnEvent
                    override fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }
                """))

            result.shouldCompile()
        }

        @Test
        fun `overridden with the annotation used via a type alias`() {
            val result = compile(kotlinFile("ScheduledInspection", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                typealias OnEvent = React

                open class BaseInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @React
                    open fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }

                class ScheduledInspection : BaseInspection() {

                    @OnEvent
                    override fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }
                """))

            result.shouldCompile()
        }

    }

    @Nested inner class
    `not report a suppressed` {

        @Test
        fun `Kotlin function`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @Subscribe
                    @Suppress("unused", "MisplacedReceptorAnnotation")
                    fun on(event: StatusReported) = Unit
                }
                """))

            result.shouldCompile()
        }

        @Test
        fun `Java method`() {
            val result = compile(javaFile("InspectionProcess", """
                package io.spine.given.devices;

                import io.spine.core.Subscribe;
                import io.spine.given.devices.events.StatusReported;
                import io.spine.server.procman.ProcessManager;

                class InspectionProcess
                        extends ProcessManager<DeviceId, Inspection, Inspection.Builder> {

                    @Subscribe
                    @SuppressWarnings("MisplacedReceptorAnnotation")
                    void on(StatusReported event) {
                    }
                }
                """))

            result.shouldCompile()
        }

        @Test
        fun `function suppressed with the former ID`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @Subscribe
                    @Suppress("unused", "MisplacedReceptor")
                    fun on(event: StatusReported) = Unit
                }
                """))

            result.shouldCompile()
        }

        @Test
        fun `function of a suppressed class`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.procman.ProcessManager

                @Suppress("MisplacedReceptorAnnotation")
                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @Subscribe
                    fun on(event: StatusReported) = Unit
                }
                """))

            result.shouldCompile()
        }

        @Test
        fun `function in a suppressed file`() {
            val result = compile(kotlinFile("InspectionProcess", """
                @file:Suppress("MisplacedReceptorAnnotation")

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

            result.shouldCompile()
        }

        @Test
        fun `class inheriting a receptor`() {
            val result = compile(kotlinFile("ScheduledInspection", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                open class BaseInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @React
                    fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }

                @Suppress("MisplacedReceptorAnnotation")
                class ScheduledInspection : BaseInspection()
                """))

            result.shouldCompile()
        }

        @Test
        fun `class implementing an interface with an unsupported receptor`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.procman.ProcessManager

                interface StatusSubscriber {

                    @Subscribe
                    fun on(event: StatusReported) = Unit
                }

                @Suppress("MisplacedReceptorAnnotation")
                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>(),
                    StatusSubscriber
                """))

            result.shouldCompile()
        }

        @Test
        fun `inherited receptor`() {
            val result = compile(kotlinFile("ScheduledInspection", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                abstract class BaseInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @React
                    @Suppress("MisplacedReceptorAnnotation")
                    fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }

                class ScheduledInspection : BaseInspection()
                """))

            result.shouldCompile()
        }

        @Test
        fun `function of an interface`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.procman.ProcessManager

                interface StatusSubscriber {

                    @Subscribe
                    @Suppress("MisplacedReceptorAnnotation")
                    fun on(event: StatusReported) = Unit
                }

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>(),
                    StatusSubscriber
                """))

            result.shouldCompile()
        }

        @Test
        fun `override of a suppressed interface function in a superclass`() {
            val result = compile(kotlinFile("ScheduledInspection", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                interface StatusReactor {

                    @React
                    @Suppress("MisplacedReceptorAnnotation")
                    fun on(event: StatusReported): NoReaction
                }

                open class BaseInspection :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>(),
                    StatusReactor {

                    @React
                    @Suppress("MisplacedReceptorAnnotation")
                    override fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }

                class ScheduledInspection : BaseInspection()
                """))

            result.shouldCompile()
        }
    }

    @Test
    fun `check a class whose superclass is generated in a later round`() {
        val result = newCompilation(
            GeneratingProcessorProvider(),
            ReceptorPlacementProcessorProvider()
        ).apply {
            sources = listOf(kotlinFile("DailyInspection", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported

                class DailyInspection : GeneratedInspection() {

                    @Subscribe
                    fun onStatus(event: StatusReported) = Unit
                }
                """))
        }.compileSilently()

        result.exitCode shouldBe COMPILATION_ERROR
        result.messages.let {
            it shouldContain "`$PKG.DailyInspection.onStatus(StatusReported)` is annotated" +
                    " with $SUBSCRIBE_REF, but process managers do not subscribe to events"
            it shouldContain "`$PKG.GeneratedInspection.on(StatusReported)` is annotated" +
                    " with $REACT_REF, but it $DECLARED_IN_SUPERTYPE `$PKG.DailyInspection`"
        }
    }

    @Test
    fun `not report a class with an unresolved supertype`() {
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
            it shouldNotContain DECLARED_IN_SUPERTYPE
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

        result.shouldCompile()
    }

    @Nested inner class
    `if the classpath of processors has no Receptors` {

        /**
         * The provider that finds no `Receptors`, as when a project forces an older
         * server for its KSP configurations.
         */
        private val provider = ReceptorPlacementProcessorProvider(
            classLoader = URLClassLoader(arrayOf(), null)
        )

        @Test
        fun `warn that the check is off if the code uses the server with Receptors`() {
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
                """), provider = provider)

            result.shouldCompile()
            result.messages shouldContainOnlyOnce
                    "Misplaced receptors are not checked at compile time"
        }

        @Test
        fun `warn once if the processing takes several rounds`() {
            val result = newCompilation(GeneratingProcessorProvider(), provider).apply {
                sources = listOf(kotlinFile("DailyInspection", """
                    package io.spine.given.devices

                    class DailyInspection : GeneratedInspection()
                    """))
            }.compileSilently()

            result.shouldCompile()
            result.messages shouldContainOnlyOnce
                    "Misplaced receptors are not checked at compile time"
        }

        @Test
        fun `skip the check silently if the code does not use the server`() {
            val result = compile(kotlinFile("StatusWatcher", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported

                class StatusWatcher {

                    @Subscribe
                    fun on(event: StatusReported) = Unit
                }
                """), withServer = false, provider = provider)

            result.shouldCompile()
            result.messages shouldNotContain "Misplaced receptors are not checked"
        }
    }

    @Test
    fun `look for Receptors by its name`() {
        ReceptorPlacementProcessorProvider.RECEPTORS_CLASS shouldBe Receptors::class.java.name
    }

    /**
     * Application classes should not declare `@Receptors`. The processor cannot load
     * a class declared in the compiled sources, so it does not check the classes
     * deriving from such a class, and leaves them to the runtime.
     */
    @Test
    fun `skip a base class declared in the sources`() {
        val result = compile(kotlinFile("StatusHandler", """
            package io.spine.given.devices

            import io.spine.core.Subscribe
            import io.spine.given.devices.events.StatusReported
            import io.spine.server.event.React
            import io.spine.server.model.Receptors

            @Receptors(React::class)
            abstract class CustomHandler {

                @Subscribe
                fun on(event: StatusReported) = Unit
            }

            class StatusHandler : CustomHandler()
            """))

        result.shouldCompile()
    }

    /**
     * The binary name of a nested class differs from its qualified name. The processor
     * loads the base class by the binary name, so it finds a nested base class too.
     */
    @Test
    fun `load a nested base class`() {
        val result = newCompilation(ReceptorPlacementProcessorProvider()).apply {
            classpaths = classpaths + NestedBases::class.java.classpathFile()
            sources = listOf(kotlinFile("StatusMonitor", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported
                import io.spine.tools.core.jvm.receptor.given.NestedBases

                class StatusMonitor : NestedBases.StatusReactor() {

                    @Subscribe
                    fun on(event: StatusReported) = Unit
                }
                """))
        }.compileSilently()

        result.exitCode shouldBe COMPILATION_ERROR
        result.messages shouldContain "The function `$PKG.StatusMonitor.on(StatusReported)`" +
                " is annotated with $SUBSCRIBE_REF, but status reactors do not subscribe" +
                " to events. Please use $REACT_REF" +
                " to handle events in a status reactor. Any status reactor class with this" +
                " function would fail at runtime with $RUNTIME_ERROR."
    }
}

/**
 * Generates an open process manager, `GeneratedInspection`, with a receptor
 * in the first round.
 *
 * The classes extending the generated one have unresolved supertypes in the first
 * round, so [ReceptorPlacementProcessor] checks them in the next round.
 */
private class GeneratingProcessorProvider : SymbolProcessorProvider {

    override fun create(environment: SymbolProcessorEnvironment): SymbolProcessor =
        object : SymbolProcessor {

            private var generated = false

            override fun process(resolver: Resolver): List<KSAnnotated> {
                if (!generated) {
                    generated = true
                    environment.codeGenerator
                        .createNewFile(
                            dependencies = Dependencies(aggregating = false),
                            packageName = "io.spine.given.devices",
                            fileName = "GeneratedInspection"
                        )
                        .use { it.write(generatedInspection.toByteArray()) }
                }
                return emptyList()
            }
        }

    private companion object {

        /**
         * The source code of the generated process manager.
         */
        private val generatedInspection = """
            package io.spine.given.devices

            import io.spine.given.devices.events.StatusReported
            import io.spine.server.event.NoReaction
            import io.spine.server.event.React
            import io.spine.server.procman.ProcessManager

            open class GeneratedInspection :
                ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                @React
                fun on(event: StatusReported): NoReaction =
                    NoReaction.getDefaultInstance()
            }
            """.trimIndent()
    }
}
