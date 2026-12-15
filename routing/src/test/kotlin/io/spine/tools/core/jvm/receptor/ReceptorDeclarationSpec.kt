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
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldContainOnlyOnce
import io.kotest.matchers.string.shouldNotContain
import io.spine.logging.testing.ConsoleTap
import io.spine.server.model.MisplacedReceptorAnnotationError
import io.spine.server.model.PropertyAccessor
import io.spine.tools.core.jvm.receptor.given.AccessorReactor
import io.spine.tools.core.jvm.receptor.given.AmbiguousReactor
import io.spine.tools.core.jvm.receptor.given.SourceGeneratingProvider
import io.spine.tools.core.jvm.receptor.given.StaticReactor
import io.spine.tools.core.jvm.routing.processor.classpathFile
import io.spine.tools.core.jvm.routing.processor.compileSilently
import io.spine.tools.core.jvm.routing.processor.javaFile
import io.spine.tools.core.jvm.routing.processor.kotlinFile
import io.spine.tools.core.jvm.routing.processor.newCompilation
import java.io.File
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

/**
 * Checks that [ReceptorPlacementProcessor] rejects receptor annotations put on static
 * methods and property accessors, and receptors returning deprecated signal types.
 *
 * The texts of the diagnostics come from the CoreJvm server, followed by the sentence
 * saying that the handler class would fail at runtime or, for property accessors, by
 * the reference to the documentation of the annotation. They are spelled out here, so that
 * the tests pin the text the developers see.
 *
 * The tests use types from the Protobuf code generated for the `given.devices` proto package.
 */
@OptIn(ExperimentalCompilerApi::class) // For `KotlinCompilation` and its results.
@DisplayName("`ReceptorPlacementProcessor` should")
internal class ReceptorDeclarationSpec {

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
         * A fragment of the diagnostic about a receptor annotation on an accessor.
         */
        private const val ON_ACCESSOR = "property accessors cannot be receptors"

        private const val REACT_REF = "`@React`"
        private const val SUBSCRIBE_REF = "`@Subscribe`"
        private const val SEE_REACT = "See the documentation of $REACT_REF for details."

        /**
         * The package of the classes declared in the tests.
         */
        private const val PKG = "io.spine.given.devices"

        /**
         * The reference to the error that the runtime throws for a misplaced receptor
         * annotation.
         */
        private const val MISPLACED_ERROR = "`MisplacedReceptorAnnotationError`"

        /**
         * The reference to the error that the runtime throws for a receptor returning
         * a deprecated signal type.
         */
        private const val DEPRECATED_ERROR = "`DeprecatedResultError`"

        /**
         * The start of a line describing a misplaced receptor in the message of
         * the runtime error.
         */
        private const val PROBLEM_BULLET = " - "
    }

    private fun compile(vararg sources: SourceFile): JvmCompilationResult =
        newCompilation(ReceptorPlacementProcessorProvider(), withServer = true)
            .apply { this.sources = sources.toList() }
            .compileSilently()

    /**
     * Compiles the given source file with the given library in the classpath.
     */
    private fun compileWith(library: File, source: SourceFile): JvmCompilationResult =
        newCompilation(ReceptorPlacementProcessorProvider())
            .apply {
                classpaths = classpaths + library
                sources = listOf(source)
            }
            .compileSilently()

    /**
     * Asserts that the compilation reports once each of the problems for which the runtime
     * rejects the given handler class of the [source], and no other misplaced receptor.
     */
    private fun JvmCompilationResult.shouldReportAsRuntime(
        source: SourceFile,
        handlerClass: String,
        vararg libraries: File
    ) {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            source.buildModel("$PKG.$handlerClass", *libraries)
        }
        val problems = error.message.orEmpty().lines()
            .filter { it.startsWith(PROBLEM_BULLET) }
            .map { it.removePrefix(PROBLEM_BULLET) }
        exitCode shouldBe COMPILATION_ERROR
        problems.forEach { messages shouldContainOnlyOnce it }
        messages.split("is annotated with").size - 1 shouldBe problems.size
    }

    private fun JvmCompilationResult.shouldCompile() {
        withClue(messages) {
            exitCode shouldBe OK
        }
    }

    @Nested inner class
    `report a static receptor` {

        @Test
        fun `declared in Java`() {
            val result = compile(javaFile("InspectionProcess", """
                package io.spine.given.devices;

                import io.spine.given.devices.events.StatusReported;
                import io.spine.server.event.React;
                import io.spine.server.event.NoReaction;
                import io.spine.server.procman.ProcessManager;

                class InspectionProcess
                        extends ProcessManager<DeviceId, Inspection, Inspection.Builder> {

                    @React
                    static NoReaction on(StatusReported event) {
                        return NoReaction.getDefaultInstance();
                    }
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContain
                    "The method `$PKG.InspectionProcess.on(StatusReported)` is annotated" +
                    " with $REACT_REF, but it is static, and only instance methods can be" +
                    " receptors. Please remove the `static` modifier." +
                    " Any process manager class with this method would fail at runtime" +
                    " with $MISPLACED_ERROR."
        }

        @Test
        fun `of a companion object as a method of the enclosing class`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    companion object {

                        @JvmStatic
                        @React
                        fun on(event: StatusReported): NoReaction =
                            NoReaction.getDefaultInstance()
                    }
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce
                    "The function `$PKG.InspectionProcess.on(StatusReported)` is annotated" +
                    " with $REACT_REF, but it is static, and only instance functions can be" +
                    " receptors. Please declare it in the class without `@JvmStatic`." +
                    " Any process manager class with this function would fail at runtime" +
                    " with $MISPLACED_ERROR."
        }

        @Test
        fun `with an unsupported annotation as unsupported`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    companion object {

                        @JvmStatic
                        @Subscribe
                        fun on(event: StatusReported) = Unit
                    }
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContain "The function `$PKG.InspectionProcess.on(StatusReported)`" +
                        " is annotated with $SUBSCRIBE_REF, but process managers do not" +
                        " subscribe to events"
                it shouldNotContain "but it is static"
            }
        }

        @Test
        fun `of a companion object of an interface at the implementing class`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.DeviceRegistered
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                interface StatusHandler {

                    companion object {

                        @JvmStatic
                        @React
                        fun on(event: StatusReported) = Unit

                        @JvmStatic
                        @Subscribe
                        fun watch(event: StatusReported) = Unit

                        @JvmStatic
                        @React
                        @Subscribe
                        fun both(event: StatusReported) = Unit

                        @React
                        fun notStatic(event: DeviceRegistered) = Unit
                    }
                }

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>(),
                    StatusHandler
                """))

            val handler = "The function `$PKG.StatusHandler"
            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContainOnlyOnce "$handler.on(StatusReported)` is annotated with" +
                        " $REACT_REF, but it is static"
                it shouldContainOnlyOnce "$handler.watch(StatusReported)` is annotated with" +
                        " $SUBSCRIBE_REF, but process managers do not subscribe to events"
                it shouldContainOnlyOnce "$handler.both(StatusReported)` is annotated with" +
                        " $REACT_REF and $SUBSCRIBE_REF"
                it shouldNotContain "notStatic"
            }
        }

        @Test
        fun `of a superclass once, at the function`() {
            val result = compile(javaFile("AbstractProcess", """
                package io.spine.given.devices;

                import io.spine.given.devices.events.StatusReported;
                import io.spine.server.event.NoReaction;
                import io.spine.server.event.React;
                import io.spine.server.procman.ProcessManager;

                abstract class AbstractProcess
                        extends ProcessManager<DeviceId, Inspection, Inspection.Builder> {

                    @React
                    static NoReaction on(StatusReported event) {
                        return NoReaction.getDefaultInstance();
                    }
                }
                """), javaFile("InspectionProcess", """
                package io.spine.given.devices;

                class InspectionProcess extends AbstractProcess {
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce "`$PKG.AbstractProcess.on(StatusReported)`"
        }

        @Test
        fun `of an interface at the implementing class`() {
            val result = compile(
                javaFile("StatusHandler", """
                    package io.spine.given.devices;

                    import io.spine.given.devices.events.StatusReported;
                    import io.spine.server.event.NoReaction;
                    import io.spine.server.event.React;

                    interface StatusHandler {

                        @React
                        static NoReaction on(StatusReported event) {
                            return NoReaction.getDefaultInstance();
                        }
                    }
                    """),
                javaFile("InspectionProcess", """
                    package io.spine.given.devices;

                    import io.spine.server.procman.ProcessManager;

                    class InspectionProcess
                            extends ProcessManager<DeviceId, Inspection, Inspection.Builder>
                            implements StatusHandler {
                    }
                    """)
            )

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContainOnlyOnce
                        "The method `$PKG.StatusHandler.on(StatusReported)` is annotated" +
                        " with $REACT_REF, but it is static, and only instance methods can" +
                        " be receptors. Please remove the `static` modifier." +
                        " The process manager class `$PKG.InspectionProcess` would fail" +
                        " at runtime with $MISPLACED_ERROR."
                it shouldNotContain "is declared in a supertype of"
            }
        }
    }

    @Nested inner class
    `report several receptor annotations` {

        @Test
        fun `of a method, and no other problem of it`() {
            val result = compile(javaFile("InspectionProcess", """
                package io.spine.given.devices;

                import io.spine.core.Subscribe;
                import io.spine.given.devices.events.StatusReported;
                import io.spine.server.event.NoReaction;
                import io.spine.server.event.React;
                import io.spine.server.procman.ProcessManager;

                class InspectionProcess
                        extends ProcessManager<DeviceId, Inspection, Inspection.Builder> {

                    @Subscribe
                    @React
                    static NoReaction on(StatusReported event) {
                        return NoReaction.getDefaultInstance();
                    }
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContainOnlyOnce
                        "The method `$PKG.InspectionProcess.on(StatusReported)` is annotated" +
                        " with $REACT_REF and $SUBSCRIBE_REF, but a method can have only one" +
                        " receptor annotation. Please keep the annotation that matches what" +
                        " the method accepts and returns. Any process manager class with" +
                        " this method would fail at runtime with $MISPLACED_ERROR."
                it shouldContainOnlyOnce "is annotated with"
            }
        }

        @Test
        fun `that the base class supports, rather than a deprecated result`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.command.Command
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @Suppress("DEPRECATION")
                    @Command
                    @React
                    fun on(event: StatusReported): List<io.spine.server.model.Nothing> =
                        listOf()
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContainOnlyOnce "is annotated with `@Command` and $REACT_REF," +
                        " but a function can have only one receptor annotation"
                it shouldNotContain DEPRECATED_ERROR
            }
        }

        @Test
        fun `of a property accessor`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @get:React
                    @get:Subscribe
                    val lastStatus: StatusReported = StatusReported.getDefaultInstance()
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContainOnlyOnce
                        "The function `$PKG.InspectionProcess.getLastStatus()` is annotated" +
                        " with $REACT_REF and $SUBSCRIBE_REF, but a function can have only one" +
                        " receptor annotation."
                it shouldContainOnlyOnce "See the documentation of $REACT_REF and" +
                        " $SUBSCRIBE_REF for details."
                it shouldNotContain ON_ACCESSOR
            }
        }

        @Test
        fun `of a function of an interface, at the implementing class`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                interface StatusHandler {

                    @React
                    @Subscribe
                    fun on(event: StatusReported): NoReaction
                }

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>(),
                    StatusHandler {

                    @React
                    override fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContainOnlyOnce "The function `$PKG.StatusHandler.on(StatusReported)`" +
                        " is annotated with $REACT_REF and $SUBSCRIBE_REF"
                it shouldContainOnlyOnce "The process manager class `$PKG.InspectionProcess`" +
                        " would fail at runtime with $MISPLACED_ERROR."
                it shouldContainOnlyOnce "is annotated with"
            }
        }

        @Test
        fun `of a static method of an interface, at the implementing class`() {
            val result = compile(javaFile("StatusHandler", """
                package io.spine.given.devices;

                import io.spine.core.Subscribe;
                import io.spine.given.devices.events.StatusReported;
                import io.spine.server.event.React;

                interface StatusHandler {

                    @React
                    @Subscribe
                    static void on(StatusReported event) {
                    }
                }
                """), javaFile("InspectionProcess", """
                package io.spine.given.devices;

                import io.spine.server.procman.ProcessManager;

                class InspectionProcess
                        extends ProcessManager<DeviceId, Inspection, Inspection.Builder>
                        implements StatusHandler {
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContainOnlyOnce "The method `$PKG.StatusHandler.on(StatusReported)`" +
                        " is annotated with $REACT_REF and $SUBSCRIBE_REF"
                it shouldContainOnlyOnce "is annotated with"
            }
        }

        @Test
        fun `of a function of a superclass once, at the function`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                abstract class AbstractProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @React
                    @Subscribe
                    open fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }

                class InspectionProcess : AbstractProcess()
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContainOnlyOnce "The function `$PKG.AbstractProcess.on(StatusReported)`" +
                        " is annotated with $REACT_REF and $SUBSCRIBE_REF"
                it shouldContainOnlyOnce "is annotated with"
            }
        }

        @Test
        fun `of a function of a library superclass, at the class`() {
            val result = newCompilation(ReceptorPlacementProcessorProvider()).apply {
                classpaths = classpaths + AmbiguousReactor::class.java.classpathFile()
                sources = listOf(kotlinFile("StatusWatcher", """
                    package io.spine.given.devices

                    import io.spine.server.event.NoReaction
                    import io.spine.server.event.React
                    import io.spine.tools.core.jvm.receptor.given.AmbiguousReactor

                    class StatusWatcher : AmbiguousReactor() {

                        @React
                        override fun on(event: NoReaction): NoReaction = event
                    }
                    """))
            }.compileSilently()

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContainOnlyOnce "AmbiguousReactor.on(NoReaction)` is annotated with" +
                        " $REACT_REF and $SUBSCRIBE_REF"
                it shouldContainOnlyOnce "The event reactor class `$PKG.StatusWatcher` would" +
                        " fail at runtime with $MISPLACED_ERROR."
            }
        }

        @Test
        fun `unless it is suppressed`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @Suppress("MisplacedReceptorAnnotation")
                    @React
                    @Subscribe
                    fun on(event: StatusReported): NoReaction = NoReaction.getDefaultInstance()
                }
                """))

            result.shouldCompile()
        }
    }

    /**
     * A member of a companion object annotated with `@JvmStatic` is compiled to
     * an instance method of the companion object and a static method of the enclosing class.
     */
    @Nested inner class
    `check a companion object which is a handler` {

        @Test
        fun `reporting the instance methods of its static members`() {
            val result = compile(kotlinFile("Watcher", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.DeviceRegistered
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.AbstractEventReactor
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class Watcher {

                    companion object : AbstractEventReactor() {

                        @JvmStatic
                        @Subscribe
                        fun watch(event: StatusReported) = Unit

                        @JvmStatic
                        @React
                        @Suppress("DEPRECATION")
                        fun on(event: StatusReported): List<io.spine.server.model.Nothing> =
                            listOf()

                        @JvmStatic
                        @get:React
                        val status: StatusReported = StatusReported.getDefaultInstance()
                    }
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContainOnlyOnce "`$PKG.Watcher.Companion.watch(StatusReported)` is" +
                        " annotated with $SUBSCRIBE_REF, but event reactors do not subscribe"
                it shouldContainOnlyOnce "`$PKG.Watcher.Companion.on(StatusReported)` returns" +
                        " the deprecated `io.spine.server.model.Nothing`"
                it shouldContainOnlyOnce "`$PKG.Watcher.Companion.status` is annotated with" +
                        " $REACT_REF, but $ON_ACCESSOR"
                it shouldNotContain "but it is static"
            }
        }

        @Test
        fun `accepting its receptors if the enclosing class is not a handler`() {
            val result = compile(kotlinFile("Watcher", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.DeviceRegistered
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.AbstractEventReactor
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class Watcher {

                    companion object : AbstractEventReactor() {

                        @JvmStatic
                        @React
                        fun on(event: StatusReported): NoReaction =
                            NoReaction.getDefaultInstance()
                    }
                }
                """))

            result.shouldCompile()
        }

        @Test
        fun `reporting each method which is misplaced in its class`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.DeviceRegistered
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.AbstractEventReactor
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    companion object : AbstractEventReactor() {

                        @JvmStatic
                        @React
                        internal fun on(event: StatusReported): NoReaction =
                            NoReaction.getDefaultInstance()

                        @JvmStatic
                        @Subscribe
                        fun watch(event: DeviceRegistered) = Unit
                    }
                }
                """))

            val process = "The function `$PKG.InspectionProcess"
            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContainOnlyOnce "$process.on(StatusReported)` is annotated with" +
                        " $REACT_REF, but it is static"
                it shouldNotContain "Companion.on("
                it shouldContainOnlyOnce "$process.watch(DeviceRegistered)` is annotated with" +
                        " $SUBSCRIBE_REF, but process managers do not subscribe"
                it shouldContainOnlyOnce "$process.Companion.watch(DeviceRegistered)` is" +
                        " annotated with $SUBSCRIBE_REF, but event reactors do not subscribe"
            }
        }
    }

    @Test
    fun `reference an extension function with the receiver as a parameter`() {
        val result = compile(kotlinFile("InspectionProcess", """
            package io.spine.given.devices

            import io.spine.core.Subscribe
            import io.spine.given.devices.events.StatusReported
            import io.spine.server.procman.ProcessManager

            class InspectionProcess :
                ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                @Subscribe
                fun Device.on(event: StatusReported) = Unit
            }
            """))

        result.exitCode shouldBe COMPILATION_ERROR
        result.messages shouldContainOnlyOnce "The function" +
                " `$PKG.InspectionProcess.on(Device, StatusReported)` is annotated" +
                " with $SUBSCRIBE_REF"
    }

    @Nested inner class
    `not report` {

        @Test
        fun `a function of a companion object without 'JvmStatic'`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    companion object {

                        @React
                        fun on(event: StatusReported): NoReaction =
                            NoReaction.getDefaultInstance()
                    }
                }
                """))

            result.shouldCompile()
        }

        @Test
        fun `a suppressed static receptor`() {
            val result = compile(javaFile("InspectionProcess", """
                package io.spine.given.devices;

                import io.spine.given.devices.events.StatusReported;
                import io.spine.server.event.NoReaction;
                import io.spine.server.event.React;
                import io.spine.server.procman.ProcessManager;

                class InspectionProcess
                        extends ProcessManager<DeviceId, Inspection, Inspection.Builder> {

                    @React
                    @SuppressWarnings("MisplacedReceptorAnnotation")
                    static NoReaction on(StatusReported event) {
                        return NoReaction.getDefaultInstance();
                    }
                }
                """))

            result.shouldCompile()
        }

        @Test
        fun `a suppressed accessor`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @Suppress("MisplacedReceptorAnnotation")
                    @set:React
                    var lastStatus: StatusReported = StatusReported.getDefaultInstance()
                }
                """))

            result.shouldCompile()
        }

        @Test
        fun `an accessor with the suppression`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    var lastStatus: StatusReported = StatusReported.getDefaultInstance()
                        @Suppress("MisplacedReceptorAnnotation")
                        @React
                        set(value) {
                            field = value
                        }
                }
                """))

            result.shouldCompile()
        }

        @Test
        fun `an accessor with the suppression through a use-site target`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @set:Suppress("MisplacedReceptorAnnotation")
                    @set:React
                    var lastStatus: StatusReported = StatusReported.getDefaultInstance()
                }
                """))

            result.shouldCompile()
        }

        /**
         * The annotation is not applicable to a property, so the Kotlin compiler rejects it.
         */
        @Test
        fun `a property annotated without a use-site target`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @React
                    val lastStatus: StatusReported = StatusReported.getDefaultInstance()
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContain "not applicable to target"
            result.messages shouldNotContain MISPLACED_ERROR
        }

        @Test
        fun `a receptor returning a type with a star projection`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.base.EventMessage
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class Reactions<E : EventMessage> : ArrayList<E>()

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @React
                    fun on(event: StatusReported): Reactions<*> = Reactions<StatusReported>()
                }
                """))

            result.shouldCompile()
        }

        @Test
        fun `a receptor returning 'NoReaction'`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @React
                    fun on(event: StatusReported): NoReaction = NoReaction.getDefaultInstance()
                }
                """))

            result.shouldCompile()
        }

        @Test
        fun `a receptor returning a type referring to itself`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class Reactions<T : NoReaction> : ArrayList<T>(), Comparable<Reactions<T>> {
                    override fun compareTo(other: Reactions<T>): Int = size - other.size
                }

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @React
                    fun on(event: StatusReported): Reactions<NoReaction> = Reactions()
                }
                """))

            result.shouldCompile()
        }
    }

    @Nested inner class
    `report a receptor annotation on` {

        @Test
        fun `a setter`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @set:React
                    var lastStatus: StatusReported = StatusReported.getDefaultInstance()
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce
                    "The setter of the property `$PKG.InspectionProcess.lastStatus` is" +
                    " annotated with $REACT_REF, but property accessors cannot be receptors." +
                    " Please annotate a function with $REACT_REF instead. $SEE_REACT"
            result.messages shouldNotContain "would fail at runtime"
        }

        @Test
        fun `an accessor of a private property which has a method`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @get:React
                    private val computed: StatusReported
                        get() = StatusReported.getDefaultInstance()

                    @get:React
                    private val delegated by lazy { StatusReported.getDefaultInstance() }
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContainOnlyOnce "The getter of the property" +
                        " `$PKG.InspectionProcess.computed` is annotated with $REACT_REF"
                it shouldContainOnlyOnce "The getter of the property" +
                        " `$PKG.InspectionProcess.delegated` is annotated with $REACT_REF"
            }
        }

        @Test
        fun `a getter`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @get:React
                    val lastStatus: StatusReported = StatusReported.getDefaultInstance()
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce
                    "The getter of the property `$PKG.InspectionProcess.lastStatus` is" +
                    " annotated with $REACT_REF, but property accessors cannot be receptors."
        }

        @Test
        fun `an accessor as unsupported, if the base class does not support the annotation`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @set:Subscribe
                    var lastStatus: StatusReported = StatusReported.getDefaultInstance()
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContain "The function" +
                        " `$PKG.InspectionProcess.setLastStatus(StatusReported)` is annotated" +
                        " with $SUBSCRIBE_REF, but process managers do not subscribe to events"
                it shouldContain "See the documentation of $SUBSCRIBE_REF for details."
                it shouldNotContain "would fail at runtime"
                it shouldNotContain "property accessors cannot be receptors"
            }
        }

        @Test
        fun `an accessor of an extension property with the receiver as a parameter`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @get:Subscribe
                    val StatusReported.label: String
                        get() = toString()
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContain "The function" +
                    " `$PKG.InspectionProcess.getLabel(StatusReported)` is annotated" +
                    " with $SUBSCRIBE_REF"
        }
    }

    @Nested inner class
    `report an accessor wherever its property is declared` {

        @ParameterizedTest
        @ValueSource(strings = ["public", "internal", "protected", "private"])
        fun `with any visibility`(visibility: String) {
            val result = compile(kotlinFile("StatusWatcher", """
                package io.spine.given.devices

                import io.spine.server.event.AbstractEventReactor
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React

                open class StatusWatcher : AbstractEventReactor() {

                    @get:React
                    @set:React
                    $visibility var last: NoReaction = NoReaction.getDefaultInstance()
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContainOnlyOnce "The getter of the property `$PKG.StatusWatcher.last`"
                it shouldContainOnlyOnce "The setter of the property `$PKG.StatusWatcher.last`"
            }
        }

        @Test
        fun `in a class that is not a handler, an object, or a file`() {
            val result = compile(kotlinFile("StatusHolder", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.React

                class StatusHolder {

                    @set:React
                    var lastStatus: StatusReported = StatusReported.getDefaultInstance()

                    @get:React
                    @get:Subscribe
                    val both: StatusReported = StatusReported.getDefaultInstance()
                }

                object Statuses {

                    @get:React
                    val initial: StatusReported = StatusReported.getDefaultInstance()
                }

                @get:React
                val topLevel: StatusReported = StatusReported.getDefaultInstance()
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContainOnlyOnce "The setter of the property" +
                        " `$PKG.StatusHolder.lastStatus` is annotated with $REACT_REF," +
                        " but $ON_ACCESSOR"
                it shouldContainOnlyOnce "The getter of the property `$PKG.StatusHolder.both`"
                it shouldContainOnlyOnce "The getter of the property `$PKG.Statuses.initial`"
                it shouldContainOnlyOnce "The getter of the property `$PKG.topLevel`"
            }
        }

        @Test
        fun `in an interface, once, and not at the implementing classes`() {
            val source = kotlinFile("StatusWatcher", """
                package io.spine.given.devices

                import io.spine.server.event.AbstractEventReactor
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React

                interface StatusHolder {

                    @get:React
                    val last: NoReaction

                    companion object {

                        @JvmStatic
                        @get:React
                        val shared: NoReaction = NoReaction.getDefaultInstance()
                    }
                }

                class StatusWatcher : AbstractEventReactor(), StatusHolder {

                    override val last: NoReaction = NoReaction.getDefaultInstance()
                }

                class AnotherWatcher : AbstractEventReactor(), StatusHolder {

                    override val last: NoReaction = NoReaction.getDefaultInstance()
                }
                """)
            val result = compile(source)

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContainOnlyOnce
                        "The getter of the property `$PKG.StatusHolder.last` is annotated" +
                        " with $REACT_REF, but property accessors cannot be receptors." +
                        " Please annotate a function with $REACT_REF instead. $SEE_REACT"
                it shouldContainOnlyOnce
                        "The getter of the property `$PKG.StatusHolder.Companion.shared`"
                it shouldNotContain "would fail at runtime"
            }
        }
    }

    /**
     * The runtime does not see such an accessor, so it accepts the class. The annotation
     * has no effect, so it is an error anyway.
     */
    @Nested inner class
    `report an accessor without a method` {

        @Test
        fun `of a private property`() {
            val source = kotlinFile("StatusWatcher", """
                package io.spine.given.devices

                import io.spine.server.event.AbstractEventReactor
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React

                class StatusWatcher : AbstractEventReactor() {

                    @get:React
                    @set:React
                    private var last: NoReaction = NoReaction.getDefaultInstance()
                }
                """)
            val result = compile(source)

            shouldNotThrowAny { source.buildModel("$PKG.StatusWatcher") }
            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContainOnlyOnce
                        "The getter of the property `$PKG.StatusWatcher.last` is annotated" +
                        " with $REACT_REF, but property accessors cannot be receptors." +
                        " Please annotate a function with $REACT_REF instead."
                it shouldContainOnlyOnce "The setter of the property" +
                        " `$PKG.StatusWatcher.last` is annotated with $REACT_REF"
                it shouldNotContain "would fail at runtime"
            }
        }

        @Test
        fun `of a property compiled to a field`() {
            val source = kotlinFile("StatusWatcher", """
                package io.spine.given.devices

                import io.spine.server.event.AbstractEventReactor
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React

                class StatusWatcher : AbstractEventReactor() {

                    @JvmField
                    @get:React
                    val last: NoReaction = NoReaction.getDefaultInstance()
                }
                """)
            val result = compile(source)

            shouldNotThrowAny { source.buildModel("$PKG.StatusWatcher") }
            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContainOnlyOnce
                        "The getter of the property `$PKG.StatusWatcher.last` is annotated" +
                        " with $REACT_REF, but property accessors cannot be receptors." +
                        " Please annotate a function with $REACT_REF instead."
                it shouldNotContain "would fail at runtime"
            }
        }

        @Test
        fun `for every receptor annotation`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.command.Assign
                import io.spine.server.command.Command
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @JvmField
                    @get:Assign
                    val assigned: StatusReported = StatusReported.getDefaultInstance()

                    @JvmField
                    @get:Command
                    val commanded: StatusReported = StatusReported.getDefaultInstance()

                    @JvmField
                    @set:React
                    var reacted: StatusReported = StatusReported.getDefaultInstance()

                    @JvmField
                    @get:Subscribe
                    val subscribed: StatusReported = StatusReported.getDefaultInstance()

                    @JvmField
                    @get:React
                    @get:Subscribe
                    val both: StatusReported = StatusReported.getDefaultInstance()
                }
                """))

            val process = "$PKG.InspectionProcess"
            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContainOnlyOnce "The getter of the property `$process.assigned`" +
                        " is annotated with `@Assign`, but $ON_ACCESSOR"
                it shouldContainOnlyOnce "The getter of the property `$process.commanded`" +
                        " is annotated with `@Command`, but $ON_ACCESSOR"
                it shouldContainOnlyOnce "The setter of the property `$process.reacted`" +
                        " is annotated with $REACT_REF, but $ON_ACCESSOR"
                it shouldContainOnlyOnce "`$process.getSubscribed()` is annotated" +
                        " with $SUBSCRIBE_REF, but process managers do not subscribe to events"
                it shouldContainOnlyOnce "`$process.getBoth()` is annotated" +
                        " with $REACT_REF and $SUBSCRIBE_REF"
                it shouldNotContain "would fail at runtime"
            }
        }

        @Test
        fun `unless it is suppressed`() {
            val result = compile(kotlinFile("StatusWatcher", """
                package io.spine.given.devices

                import io.spine.server.event.AbstractEventReactor
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React

                class StatusWatcher : AbstractEventReactor() {

                    @Suppress("MisplacedReceptorAnnotation")
                    @JvmField
                    @get:React
                    val last: NoReaction = NoReaction.getDefaultInstance()
                }
                """))

            result.shouldCompile()
        }
    }

    /**
     * A handler class has these members through its supertypes. No class in the sources that
     * derives from a base class declares them, so they are reported at the handler class.
     */
    @Nested inner class
    `report at the handler class` {

        private val accessorLibrary = AccessorReactor::class.java.classpathFile()

        private val accessorWatcher = kotlinFile("StatusWatcher", """
            package io.spine.given.devices

            import io.spine.tools.core.jvm.receptor.given.AccessorReactor

            class StatusWatcher : AccessorReactor()
            """)

        @Test
        fun `an accessor of a library superclass`() {
            val result = compileWith(accessorLibrary, accessorWatcher)

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce
                    "The getter of the property `${AccessorReactor::class.java.name}.last`" +
                    " is annotated with $REACT_REF, but property accessors cannot be" +
                    " receptors. Please annotate a function with $REACT_REF instead. $SEE_REACT"
        }

        @Test
        fun `the accessors of a library superclass that the runtime rejects`() {
            val result = compileWith(accessorLibrary, accessorWatcher)

            result.shouldReportAsRuntime(accessorWatcher, "StatusWatcher", accessorLibrary)
            result.messages.let {
                val library = AccessorReactor::class.java.name
                it shouldContain "`$library.ambiguous()`"
                it shouldContain "`$library.getShared()` is annotated with $REACT_REF," +
                        " but it is static"
                it shouldContain "The setter of the property `$library.next`"
                it shouldContain "`$library.computed`"
                it shouldContain "`$library.delegated`"
            }
        }

        @Test
        fun `the first problem of each accessor of a library interface`() {
            val library = kotlinFile("StatusHolder", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React

                interface StatusHolder {

                    @get:React
                    val last: NoReaction

                    @get:React
                    @get:Subscribe
                    val both: NoReaction

                    @set:Subscribe
                    var unsupported: NoReaction
                }
                """).compileLibrary()
            val source = kotlinFile("StatusWatcher", """
                package io.spine.given.devices

                import io.spine.server.event.AbstractEventReactor
                import io.spine.server.event.NoReaction

                class StatusWatcher : AbstractEventReactor(), StatusHolder {
                    override val last: NoReaction = NoReaction.getDefaultInstance()
                    override val both: NoReaction = NoReaction.getDefaultInstance()
                    override var unsupported: NoReaction = NoReaction.getDefaultInstance()
                }
                """)
            val result = compileWith(library, source)

            result.shouldReportAsRuntime(source, "StatusWatcher", library)
            result.messages.let {
                it shouldContainOnlyOnce "The getter of the property `$PKG.StatusHolder.last`"
                it shouldContainOnlyOnce "The function `$PKG.StatusHolder.getBoth()`" +
                        " is annotated with $REACT_REF and $SUBSCRIBE_REF"
                it shouldContainOnlyOnce "The function" +
                        " `$PKG.StatusHolder.setUnsupported(NoReaction)` is annotated" +
                        " with $SUBSCRIBE_REF, but event reactors do not subscribe"
            }
        }

        @Test
        fun `a static function of a library superclass`() {
            val library = StaticReactor::class.java.classpathFile()
            val source = kotlinFile("StatusWatcher", """
                package io.spine.given.devices

                import io.spine.tools.core.jvm.receptor.given.StaticReactor

                class StatusWatcher : StaticReactor()
                """)
            val result = compileWith(library, source)

            result.shouldReportAsRuntime(source, "StatusWatcher", library)
            result.messages shouldContainOnlyOnce
                    "The function `${StaticReactor::class.java.name}.on(NoReaction)`" +
                    " is annotated with $REACT_REF, but it is static, and only instance" +
                    " functions can be receptors. Please declare it in the class" +
                    " without `@JvmStatic`." +
                    " The event reactor class `$PKG.StatusWatcher` would fail at runtime" +
                    " with $MISPLACED_ERROR."
        }

        @Test
        fun `the methods of a Java library superclass`() {
            val library = javaFile("LibraryReactor", """
                package io.spine.given.devices;

                import io.spine.core.Subscribe;
                import io.spine.server.event.AbstractEventReactor;
                import io.spine.server.event.NoReaction;
                import io.spine.server.event.React;

                public abstract class LibraryReactor extends AbstractEventReactor {

                    @React
                    static NoReaction onStatic(NoReaction event) {
                        return event;
                    }

                    @React
                    @Subscribe
                    void both(NoReaction event) {
                    }

                    @React
                    NoReaction on(NoReaction event) {
                        return event;
                    }
                }
                """).compileLibrary()
            val source = kotlinFile("StatusWatcher", """
                package io.spine.given.devices

                class StatusWatcher : LibraryReactor()
                """)
            val result = compileWith(library, source)

            result.shouldReportAsRuntime(source, "StatusWatcher", library)
            result.messages shouldContainOnlyOnce
                    "The method `$PKG.LibraryReactor.onStatic(NoReaction)` is annotated" +
                    " with $REACT_REF, but it is static, and only instance methods can be" +
                    " receptors. Please remove the `static` modifier." +
                    " The event reactor class `$PKG.StatusWatcher` would fail at runtime" +
                    " with $MISPLACED_ERROR."
        }

        @Test
        fun `nothing for an unsupported annotation in a library superclass`() {
            val library = kotlinFile("LibraryReactor", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.server.event.AbstractEventReactor
                import io.spine.server.event.NoReaction

                open class LibraryReactor : AbstractEventReactor() {

                    @get:Subscribe
                    val last: NoReaction = NoReaction.getDefaultInstance()

                    companion object {

                        @JvmStatic
                        @Subscribe
                        fun on(event: NoReaction) = Unit
                    }
                }
                """).compileLibrary()
            val source = kotlinFile("StatusWatcher", """
                package io.spine.given.devices

                class StatusWatcher : LibraryReactor()
                """)

            compileWith(library, source).shouldCompile()
            shouldThrow<MisplacedReceptorAnnotationError> {
                source.buildModel("$PKG.StatusWatcher", library)
            }
        }

        @Test
        fun `nothing for a member of a superclass in the sources`() {
            val result = compile(kotlinFile("StatusWatcher", """
                package io.spine.given.devices

                import io.spine.server.event.AbstractEventReactor
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React

                open class BaseWatcher : AbstractEventReactor() {

                    @get:React
                    val last: NoReaction = NoReaction.getDefaultInstance()

                    companion object {

                        @JvmStatic
                        @get:React
                        val shared: NoReaction = NoReaction.getDefaultInstance()

                        @JvmStatic
                        @React
                        fun on(event: NoReaction): NoReaction = event
                    }
                }

                class StatusWatcher : BaseWatcher()
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContainOnlyOnce "`$PKG.BaseWatcher.last`"
                it shouldContainOnlyOnce "`$PKG.BaseWatcher.getShared()`"
                it shouldContainOnlyOnce "`$PKG.BaseWatcher.on(NoReaction)`"
                it shouldNotContain "The event reactor class `$PKG.StatusWatcher`"
            }
        }

        @Test
        fun `nothing if the check is suppressed at the members of an interface`() {
            val result = compile(kotlinFile("StatusWatcher", """
                package io.spine.given.devices

                import io.spine.server.event.AbstractEventReactor
                import io.spine.server.event.NoReaction
                import io.spine.server.event.React

                interface StatusHolder {

                    @Suppress("MisplacedReceptorAnnotation")
                    @get:React
                    val last: NoReaction

                    companion object {

                        @Suppress("MisplacedReceptorAnnotation")
                        @JvmStatic
                        @get:React
                        val shared: NoReaction = NoReaction.getDefaultInstance()
                    }
                }

                class StatusWatcher : AbstractEventReactor(), StatusHolder {

                    override val last: NoReaction = NoReaction.getDefaultInstance()
                }
                """))

            result.shouldCompile()
        }

        @Test
        fun `nothing if the check is suppressed at the class`() {
            val source = kotlinFile("StatusWatcher", """
                package io.spine.given.devices

                import io.spine.tools.core.jvm.receptor.given.AccessorReactor
                import io.spine.tools.core.jvm.receptor.given.StaticReactor

                @Suppress("MisplacedReceptorAnnotation")
                class StatusWatcher : AccessorReactor()

                @Suppress("MisplacedReceptorAnnotation")
                class StaticWatcher : StaticReactor()
                """)

            compileWith(accessorLibrary, source).shouldCompile()
        }
    }

    @Nested inner class
    `report an accessor of a static property of a companion object` {

        @Test
        fun `as a static method of the enclosing class`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    companion object {

                        @JvmStatic
                        @get:React
                        val lastStatus: StatusReported = StatusReported.getDefaultInstance()
                    }
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce
                    "The function `$PKG.InspectionProcess.getLastStatus()` is annotated" +
                    " with $REACT_REF, but it is static, and only instance functions can be" +
                    " receptors. Please declare it in the class without `@JvmStatic`." +
                    " $SEE_REACT"
            result.messages shouldNotContain ON_ACCESSOR
        }

        @Test
        fun `for a setter`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    companion object {

                        @JvmStatic
                        @set:React
                        var lastStatus: StatusReported = StatusReported.getDefaultInstance()
                    }
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce
                    "The function `$PKG.InspectionProcess.setLastStatus(StatusReported)`" +
                    " is annotated with $REACT_REF, but it is static"
            result.messages shouldNotContain ON_ACCESSOR
        }

        @Test
        fun `as static only for the accessor that is static`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    companion object {

                        @get:JvmStatic
                        @get:React
                        @set:React
                        var first: StatusReported = StatusReported.getDefaultInstance()

                        @get:React
                        var second: StatusReported = StatusReported.getDefaultInstance()
                            @JvmStatic
                            @React
                            set(value) {
                                field = value
                            }
                    }
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContainOnlyOnce "`$PKG.InspectionProcess.getFirst()` is annotated" +
                        " with $REACT_REF, but it is static"
                it shouldContainOnlyOnce "`$PKG.InspectionProcess.setSecond(StatusReported)`" +
                        " is annotated with $REACT_REF, but it is static"
                val companion = "$PKG.InspectionProcess.Companion"
                it shouldContainOnlyOnce "The setter of the property `$companion.first`" +
                        " is annotated with $REACT_REF, but $ON_ACCESSOR"
                it shouldContainOnlyOnce "The getter of the property `$companion.second`" +
                        " is annotated with $REACT_REF, but $ON_ACCESSOR"
            }
        }

        @Test
        fun `as unsupported, if the base class does not support the annotation`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    companion object {

                        @JvmStatic
                        @get:Subscribe
                        val lastStatus: StatusReported = StatusReported.getDefaultInstance()
                    }
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages.let {
                it shouldContain "The function `$PKG.InspectionProcess.getLastStatus()`" +
                        " is annotated with $SUBSCRIBE_REF, but process managers do not" +
                        " subscribe to events"
                it shouldNotContain "but it is static"
                it shouldNotContain ON_ACCESSOR
            }
        }

        @Test
        fun `as an accessor, if it is not static`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    companion object {

                        @get:React
                        val lastStatus: StatusReported = StatusReported.getDefaultInstance()
                    }
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce "The getter of the property" +
                    " `$PKG.InspectionProcess.Companion.lastStatus` is annotated" +
                    " with $REACT_REF, but $ON_ACCESSOR"
            result.messages shouldNotContain "but it is static"
        }
    }

    @Nested inner class
    `report a receptor returning the deprecated` {

        @Test
        fun `'Nothing'`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @Suppress("DEPRECATION")
                    @React
                    fun on(event: StatusReported): io.spine.server.model.Nothing =
                        io.spine.server.model.Nothing.getDefaultInstance()
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce
                    "The function `$PKG.InspectionProcess.on(StatusReported)` returns" +
                    " the deprecated `io.spine.server.model.Nothing`." +
                    " Please use `io.spine.server.event.NoReaction` instead." +
                    " Any process manager class with this function would fail at runtime" +
                    " with $DEPRECATED_ERROR."
        }

        @Test
        fun `'DoNothing' as a type argument`() {
            val result = compile(javaFile("StatusCommander", """
                package io.spine.given.devices;

                import io.spine.given.devices.events.StatusReported;
                import io.spine.server.command.AbstractCommander;
                import io.spine.server.command.Command;
                import java.util.Optional;

                @SuppressWarnings("deprecation")
                class StatusCommander extends AbstractCommander {

                    @Command
                    Optional<io.spine.server.model.DoNothing> on(StatusReported event) {
                        return Optional.empty();
                    }
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce
                    "The method `$PKG.StatusCommander.on(StatusReported)` returns" +
                    " the deprecated `io.spine.server.model.DoNothing`." +
                    " Please use `io.spine.server.command.DoNothing` instead." +
                    " Any commander class with this method would fail at runtime" +
                    " with $DEPRECATED_ERROR."
        }

        @Test
        fun `'Nothing' through a type alias`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                @Suppress("DEPRECATION")
                typealias Skip = io.spine.server.model.Nothing

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @React
                    fun on(event: StatusReported): List<Skip> = listOf()
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce
                    "returns the deprecated `io.spine.server.model.Nothing`"
        }

        @Test
        fun `'Nothing' as a type argument of a supertype`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                @Suppress("DEPRECATION")
                class Skips : ArrayList<io.spine.server.model.Nothing>()

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @React
                    fun on(event: StatusReported): Skips = Skips()
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce
                    "returns the deprecated `io.spine.server.model.Nothing`"
        }

        @Test
        fun `'Nothing' as an array element`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @Suppress("DEPRECATION")
                    @React
                    fun on(event: StatusReported): Array<io.spine.server.model.Nothing> =
                        arrayOf()
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce
                    "returns the deprecated `io.spine.server.model.Nothing`"
        }

        @Test
        fun `'Nothing' as the bound of a type variable`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @Suppress("DEPRECATION", "FINAL_UPPER_BOUND")
                    @React
                    fun <T : io.spine.server.model.Nothing> on(event: StatusReported): List<T> =
                        listOf()
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce
                    "returns the deprecated `io.spine.server.model.Nothing`"
        }

        @Test
        fun `'Nothing' only if it is a part of the type at runtime`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                typealias Outcome<T> = String

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @Suppress("DEPRECATION")
                    @React
                    fun on(event: StatusReported): Outcome<io.spine.server.model.Nothing> = ""
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldNotContain "the deprecated"
            // The signature is checked instead.
            result.messages shouldContainOnlyOnce "The return type does not match"
        }

        @Test
        fun `'Nothing' in a class generated in a later round`() {
            val generator = SourceGeneratingProvider("Skips", """
                package io.spine.given.devices

                @Suppress("DEPRECATION")
                class Skips : ArrayList<io.spine.server.model.Nothing>()
                """.trimIndent())
            val result = newCompilation(
                generator,
                ReceptorPlacementProcessorProvider(),
                withServer = true
            ).apply {
                sources = listOf(kotlinFile("InspectionProcess", """
                    package io.spine.given.devices

                    import io.spine.given.devices.events.StatusReported
                    import io.spine.server.event.React
                    import io.spine.server.procman.ProcessManager

                    class InspectionProcess :
                        ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                        @React
                        fun on(event: StatusReported): Skips = Skips()
                    }
                    """))
            }.compileSilently()

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce
                    "returns the deprecated `io.spine.server.model.Nothing`"
        }

        @Test
        fun `even if misplaced receptors are suppressed`() {
            val result = compile(kotlinFile("InspectionProcess", """
                package io.spine.given.devices

                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.React
                import io.spine.server.procman.ProcessManager

                class InspectionProcess :
                    ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                    @Suppress("DEPRECATION", "MisplacedReceptorAnnotation")
                    @React
                    fun on(event: StatusReported): List<io.spine.server.model.Nothing> =
                        listOf()
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContain "returns the deprecated `io.spine.server.model.Nothing`"
        }
    }

    @Nested inner class
    `turn off the check` {

        @Test
        fun `if the server in the classpath of processors is too old for it`() {
            val tooOld = ReceptorPlacementProcessorProvider(
                classLoader = HidingClassLoader(
                    hidden = PropertyAccessor::class.java.name,
                    parent = ReceptorPlacementProcessorProvider::class.java.classLoader
                )
            )
            val result = newCompilation(tooOld, withServer = true).apply {
                sources = listOf(kotlinFile("InspectionProcess", """
                    package io.spine.given.devices

                    import io.spine.given.devices.events.StatusReported
                    import io.spine.server.event.React
                    import io.spine.server.procman.ProcessManager

                    class InspectionProcess :
                        ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                        companion object {

                            @JvmStatic
                            @React
                            fun on(event: StatusReported) = Unit
                        }
                    }
                    """))
            }.compileSilently()

            result.shouldCompile()
            result.messages shouldContainOnlyOnce
                    "Misplaced receptors are not checked at compile time"
        }

        @Test
        fun `if the server has the classes, but not a function it needs`() {
            val tooOld = ReceptorPlacementProcessorProvider(
                classLoader = ReceptorPlacementProcessorProvider::class.java.classLoader,
                probeApi = { throw NoSuchMethodError("severalReceptorAnnotations") }
            )
            val result = newCompilation(tooOld).apply {
                sources = listOf(kotlinFile("InspectionProcess", """
                    package io.spine.given.devices

                    import io.spine.core.Subscribe
                    import io.spine.given.devices.events.StatusReported
                    import io.spine.server.event.NoReaction
                    import io.spine.server.event.React
                    import io.spine.server.procman.ProcessManager

                    class InspectionProcess :
                        ProcessManager<DeviceId, Inspection, Inspection.Builder>() {

                        @React
                        @Subscribe
                        fun on(event: StatusReported): NoReaction =
                            NoReaction.getDefaultInstance()
                    }
                    """))
            }.compileSilently()

            result.shouldCompile()
            result.messages shouldContainOnlyOnce
                    "Misplaced receptors are not checked at compile time"
        }

        @Test
        fun `probing the functions of the server API it needs`() {
            shouldNotThrowAny { probeServerApi() }
        }

        @Test
        fun `naming the classes of the server API it needs`() {
            val classLoader = ReceptorPlacementProcessorProvider::class.java.classLoader
            ReceptorPlacementProcessorProvider.SERVER_API_CLASSES.forEach {
                Class.forName(it, false, classLoader).name shouldBe it
            }
        }
    }
}

/**
 * A class loader which does not find the class with the [hidden] name,
 * as the class loader of an older server would not.
 */
private class HidingClassLoader(
    private val hidden: String,
    parent: ClassLoader
) : ClassLoader(parent) {

    override fun loadClass(name: String, resolve: Boolean): Class<*> {
        if (name == hidden) {
            throw ClassNotFoundException(name)
        }
        return super.loadClass(name, resolve)
    }
}
