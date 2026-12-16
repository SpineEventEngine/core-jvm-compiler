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

import com.google.protobuf.ByteString
import com.tschuchort.compiletesting.JvmCompilationResult
import com.tschuchort.compiletesting.KotlinCompilation
import com.tschuchort.compiletesting.KotlinCompilation.ExitCode.COMPILATION_ERROR
import com.tschuchort.compiletesting.SourceFile
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeIn
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldContainOnlyOnce
import io.kotest.matchers.string.shouldNotContain
import io.spine.logging.testing.ConsoleTap
import io.spine.server.model.DuplicateReceptorError
import io.spine.server.model.HandlerFieldFilterClashError
import io.spine.server.model.ModelError
import io.spine.server.model.duplicateCommandReceptors
import io.spine.server.model.duplicateEventReceptors
import io.spine.server.model.duplicateFilterValues
import io.spine.server.model.duplicateRejectionCommandReceptors
import io.spine.server.model.duplicateRejectionReceptors
import io.spine.server.model.duplicateStateSubscribers
import io.spine.server.model.filterClash
import io.spine.server.model.filteredCommandReceptor
import io.spine.server.model.filteredStateSubscriber
import io.spine.string.Stringifier
import io.spine.string.StringifierRegistry
import io.spine.tools.core.jvm.routing.processor.compileSilently
import io.spine.tools.core.jvm.routing.processor.javaFile
import io.spine.tools.core.jvm.routing.processor.kotlinFile
import io.spine.tools.core.jvm.routing.processor.newCompilation
import org.intellij.lang.annotations.Language
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * Checks that [ReceptorPlacementProcessor] reports the problems that the runtime finds
 * among the receptors of a class: argument filters that receptors cannot have,
 * duplicate receptors, and clashing filters.
 *
 * Each test compiles a class named `Handler` with the processor, and then passes the same
 * class, compiled without the processor, to the runtime. The runtime must come to
 * the same conclusion, and the error of the processor must contain its text.
 *
 * The cases follow those of `ArgumentFilterTest`, `FilterSpec`, `ReceptorMapTest`,
 * and `ProjectionClassTest` of CoreJvm.
 */
@OptIn(ExperimentalCompilerApi::class) // For `KotlinCompilation` and its results.
@DisplayName("`ReceptorPlacementProcessor` should")
internal class ReceptorScanSpec {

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
         * The qualified name of the class declared in the tests.
         */
        private const val handlerClass = "io.spine.given.devices.Handler"

        /**
         * The types that the code in the tests uses.
         */
        private val imports = listOf(
            "io.spine.core.EventContext",
            "io.spine.core.Subscribe",
            "io.spine.core.Where",
            "io.spine.given.devices.commands.RegisterDevice",
            "io.spine.given.devices.commands.ReportStatus",
            "io.spine.given.devices.events.DeviceRegistered",
            "io.spine.given.devices.events.StatusReported",
            "io.spine.server.command.AbstractAssignee",
            "io.spine.server.command.AbstractCommander",
            "io.spine.server.command.Assign",
            "io.spine.server.command.Command",
            "io.spine.server.event.AbstractEventReactor",
            "io.spine.server.event.AbstractSubscriber",
            "io.spine.server.event.NoReaction",
            "io.spine.server.event.React",
            "io.spine.server.entity.rejection.StandardRejections"
        )

        /**
         * Obtains the reference to the method of `Handler` with the given name and
         * parameters, as the runtime gives it.
         */
        private fun method(name: String, vararg parameters: String): String =
            "$handlerClass.${short(name, *parameters)}"

        /**
         * Obtains the reference to the method of `Handler` with the given name and
         * parameters within the class, as the runtime gives it.
         */
        private fun short(name: String, vararg parameters: String): String =
            "$name(${parameters.joinToString()})"

        /**
         * Obtains the texts telling that the filters of the given receptors clash,
         * in both orders, since the runtime finds them in an arbitrary order.
         */
        private fun clash(first: String, second: String) = listOf(
            filterClash(cls = handlerClass, first = first, second = second),
            filterClash(cls = handlerClass, first = second, second = first)
        )
    }

    /**
     * Converts the values of `bytes` fields to and from UTF-8 strings,
     * for which the runtime has no stringifier of its own.
     */
    private object ByteStringStringifier : Stringifier<ByteString>() {

        override fun toString(obj: ByteString): String = obj.toStringUtf8()

        override fun fromString(s: String): ByteString = ByteString.copyFromUtf8(s)
    }

    private fun kotlin(@Language("kotlin") code: String): SourceFile = kotlinFile(
        "Handler",
        "package io.spine.given.devices\n\n" +
                imports.joinToString("\n") { "import $it" } + "\n\n" + code.trimIndent()
    )

    private fun java(@Language("java") code: String): SourceFile = javaFile(
        "Handler",
        "package io.spine.given.devices;\n\n" +
                imports.joinToString("\n") { "import $it;" } + "\n\n" + code.trimIndent()
    )

    private fun compile(source: SourceFile): JvmCompilationResult =
        newCompilation(ReceptorPlacementProcessorProvider())
            .apply { sources = listOf(source) }
            .compileSilently()

    /**
     * Builds the runtime model of the `Handler` class of this source file,
     * compiled without the processor.
     */
    private fun SourceFile.buildModel() = buildModel(handlerClass)

    /**
     * Asserts that both the processor and the runtime reject the class with the given text,
     * the runtime with the error of the given type.
     *
     * @return the messages of the compilation.
     */
    private inline fun <reified E : ModelError> SourceFile.shouldBeRejected(text: String): String =
        shouldBeRejected<E>(listOf(text))

    /**
     * Asserts that both the processor and the runtime reject the class, the runtime with
     * the error of the given type and one of the given texts, and the processor with
     * the first of them.
     *
     * @return the messages of the compilation.
     */
    private inline fun <reified E : ModelError> SourceFile.shouldBeRejected(
        texts: List<String>
    ): String {
        val result = compile(this)
        withClue(result.messages) {
            result.exitCode shouldBe COMPILATION_ERROR
        }
        result.messages shouldContainOnlyOnce texts.first()
        val error = shouldThrow<E> { buildModel() }
        error.message shouldBeIn texts
        return result.messages
    }

    /**
     * Asserts that both the processor and the runtime accept the class.
     */
    private fun SourceFile.shouldBeAccepted() {
        compile(this).shouldCompile()
        shouldNotThrowAny { buildModel() }
    }

    /**
     * Asserts that the processor accepts the class, while the runtime rejects it
     * with the error of the given type.
     *
     * @return the messages of the compilation.
     */
    private inline fun <reified E : ModelError> SourceFile.shouldBeLeftToRuntime(): String {
        val result = compile(this)
        result.shouldCompile()
        shouldThrow<E> { buildModel() }
        return result.messages
    }

    /**
     * Asserts that the processor rejects the class with the given text, while
     * the runtime rejects it with the error of the given type.
     *
     * The processor leaves out the receptors at which the check is suppressed,
     * while the runtime reports them too.
     */
    private inline fun <reified E : ModelError> SourceFile.shouldBeReportedAs(text: String) {
        val result = compile(this)
        withClue(result.messages) {
            result.exitCode shouldBe COMPILATION_ERROR
        }
        result.messages shouldContainOnlyOnce text
        shouldThrow<E> { buildModel() }
    }

    @Nested inner class
    `accept an argument filter of` {

        @Test
        fun `'@Subscribe' taking an event`() {
            kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun on(@Where(field = "status", equals = "ON") event: StatusReported) = Unit
                }
                """).shouldBeAccepted()
        }

        @Test
        fun `'@React'`() {
            java("""
                class Handler extends AbstractEventReactor {
                    @React
                    NoReaction on(@Where(field = "status", equals = "ON") StatusReported event) {
                        return NoReaction.getDefaultInstance();
                    }
                }
                """).shouldBeAccepted()
        }

        @Test
        fun `'@Command' taking an event`() {
            kotlin("""
                internal class Handler : AbstractCommander() {
                    @Command
                    fun on(@Where(field = "status", equals = "ON") event: StatusReported):
                        ReportStatus = ReportStatus.getDefaultInstance()
                }
                """).shouldBeAccepted()
        }
    }

    @Nested inner class
    `reject an argument filter of` {

        @Test
        fun `'@Assign'`() {
            kotlin("""
                internal class Handler : AbstractAssignee() {
                    @Assign
                    fun handle(
                        @Where(field = "device.uuid", equals = "42") command: RegisterDevice
                    ): DeviceRegistered = DeviceRegistered.getDefaultInstance()
                }
                """).shouldBeRejected<ModelError>(
                    filteredCommandReceptor(
                        cls = handlerClass,
                        annotation = "Assign",
                        command = "RegisterDevice",
                        method = short("handle", "RegisterDevice"),
                        field = "device.uuid",
                        value = "42"
                    )
                ) shouldContain "Any assignee class with this function would fail at runtime" +
                    " with `ModelError`."
        }

        @Test
        fun `'@Assign' at the receiver of an extension function`() {
            kotlin("""
                internal class Handler : AbstractAssignee() {
                    @Assign
                    fun @receiver:Where(field = "device.uuid", equals = "42")
                        RegisterDevice.handle(): DeviceRegistered =
                        DeviceRegistered.getDefaultInstance()
                }
                """).shouldBeRejected<ModelError>(
                    filteredCommandReceptor(
                        cls = handlerClass,
                        annotation = "Assign",
                        command = "RegisterDevice",
                        method = short("handle", "RegisterDevice"),
                        field = "device.uuid",
                        value = "42"
                    )
                )
        }

        @Test
        fun `'@Assign' with another receptor of the same command`() {
            java("""
                class Handler extends AbstractAssignee {
                    @Assign
                    DeviceRegistered handle(RegisterDevice command) {
                        return DeviceRegistered.getDefaultInstance();
                    }

                    @Assign
                    DeviceRegistered handleFancy(
                            @Where(field = "device.uuid", equals = "1") RegisterDevice command) {
                        return DeviceRegistered.getDefaultInstance();
                    }
                }
                """).shouldBeRejected<ModelError>(
                    filteredCommandReceptor(
                        cls = handlerClass,
                        annotation = "Assign",
                        command = "RegisterDevice",
                        method = short("handleFancy", "RegisterDevice"),
                        field = "device.uuid",
                        value = "1"
                    )
                ) shouldNotContain DuplicateReceptorError::class.java.simpleName
        }

        @Test
        fun `'@Command' taking a command`() {
            java("""
                class Handler extends AbstractCommander {
                    @Command
                    ReportStatus on(
                            @Where(field = "device.uuid", equals = "007") RegisterDevice command) {
                        return ReportStatus.getDefaultInstance();
                    }
                }
                """).shouldBeRejected<ModelError>(
                    filteredCommandReceptor(
                        cls = handlerClass,
                        annotation = "Command",
                        command = "RegisterDevice",
                        method = short("on", "RegisterDevice"),
                        field = "device.uuid",
                        value = "007"
                    )
                )
        }

        @Test
        fun `'@Subscribe' taking an entity state`() {
            kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun on(@Where(field = "id.uuid", equals = "0") state: DeviceStatus) = Unit
                }
                """).shouldBeRejected<ModelError>(
                    filteredStateSubscriber(
                        cls = handlerClass,
                        state = "DeviceStatus",
                        method = short("on", "DeviceStatus"),
                        field = "id.uuid",
                        value = "0"
                    )
                )
        }

        @Test
        fun `unless suppressed with the ID for signatures`() {
            kotlin("""
                @Suppress("ReceptorSignature")
                internal class Handler : AbstractAssignee() {
                    @Assign
                    fun handle(
                        @Where(field = "device.uuid", equals = "42") command: RegisterDevice
                    ): DeviceRegistered = DeviceRegistered.getDefaultInstance()
                }
                """).shouldBeLeftToRuntime<ModelError>()
        }
    }

    @Nested inner class
    `reject duplicate receptors` {

        @Test
        fun `of the same command`() {
            kotlin("""
                internal class Handler : AbstractAssignee() {
                    @Assign
                    fun on(command: RegisterDevice): DeviceRegistered =
                        DeviceRegistered.getDefaultInstance()

                    @Assign
                    fun handle(command: RegisterDevice): DeviceRegistered =
                        DeviceRegistered.getDefaultInstance()
                }
                """).shouldBeRejected<DuplicateReceptorError>(
                    duplicateCommandReceptors(
                        cls = handlerClass,
                        annotation = "Assign",
                        command = "RegisterDevice",
                        methods = listOf(
                            short("handle", "RegisterDevice"),
                            short("on", "RegisterDevice")
                        )
                    )
                ) shouldContain "The assignee class `$handlerClass` would fail at runtime" +
                    " with `DuplicateReceptorError`."
        }

        @Test
        fun `of the same event, one with the context`() {
            java("""
                class Handler extends AbstractSubscriber {
                    @Subscribe
                    void on(StatusReported event) {
                    }

                    @Subscribe
                    void on(StatusReported event, EventContext context) {
                    }
                }
                """).shouldBeRejected<DuplicateReceptorError>(
                    duplicateEventReceptors(
                        cls = handlerClass,
                        annotation = "Subscribe",
                        event = "StatusReported",
                        methods = listOf(
                            short("on", "StatusReported"),
                            short("on", "StatusReported", "EventContext")
                        )
                    )
                )
        }

        @Test
        fun `filtering the same event by the same value of a field`() {
            kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun on(@Where(field = "status", equals = "ON") event: StatusReported) = Unit

                    @Subscribe
                    fun onAgain(@Where(field = "status", equals = "ON") event: StatusReported) =
                        Unit
                }
                """).shouldBeRejected<DuplicateReceptorError>(
                    duplicateFilterValues(
                        cls = handlerClass,
                        annotation = "Subscribe",
                        event = "StatusReported",
                        field = "status",
                        methods = mapOf(
                            short("on", "StatusReported") to "ON",
                            short("onAgain", "StatusReported") to "ON"
                        )
                    )
                )
        }

        @Test
        fun `of the same rejection of the same command`() {
            kotlin("""
                internal class Handler : AbstractEventReactor() {
                    @React
                    fun on(
                        rejection: StandardRejections.EntityAlreadyArchived,
                        command: RegisterDevice
                    ): NoReaction = NoReaction.getDefaultInstance()

                    @React
                    fun handle(
                        rejection: StandardRejections.EntityAlreadyArchived,
                        command: RegisterDevice
                    ): NoReaction = NoReaction.getDefaultInstance()
                }
                """).shouldBeRejected<DuplicateReceptorError>(
                    duplicateRejectionCommandReceptors(
                        cls = handlerClass,
                        annotation = "React",
                        rejection = "EntityAlreadyArchived",
                        command = "RegisterDevice",
                        methods = listOf(
                            short("handle", "EntityAlreadyArchived", "RegisterDevice"),
                            short("on", "EntityAlreadyArchived", "RegisterDevice")
                        )
                    )
                )
        }

        @Test
        fun `of the same rejection of the same command, whatever their filters`() {
            kotlin("""
                internal class Handler : AbstractEventReactor() {
                    @React
                    fun on(
                        @Where(field = "entity_id.type_url", equals = "a")
                        rejection: StandardRejections.EntityAlreadyArchived,
                        command: RegisterDevice
                    ): NoReaction = NoReaction.getDefaultInstance()

                    @React
                    fun handle(
                        @Where(field = "entity_id.type_url", equals = "b")
                        rejection: StandardRejections.EntityAlreadyArchived,
                        command: RegisterDevice
                    ): NoReaction = NoReaction.getDefaultInstance()
                }
                """).shouldBeRejected<DuplicateReceptorError>(
                    duplicateRejectionCommandReceptors(
                        cls = handlerClass,
                        annotation = "React",
                        rejection = "EntityAlreadyArchived",
                        command = "RegisterDevice",
                        methods = listOf(
                            short("handle", "EntityAlreadyArchived", "RegisterDevice"),
                            short("on", "EntityAlreadyArchived", "RegisterDevice")
                        )
                    )
                )
        }

        @Test
        fun `of the same entity state`() {
            kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun on(state: DeviceStatus) = Unit

                    @Subscribe
                    fun onAgain(state: DeviceStatus) = Unit
                }
                """).shouldBeRejected<DuplicateReceptorError>(
                    duplicateStateSubscribers(
                        cls = handlerClass,
                        state = "DeviceStatus",
                        methods = listOf(
                            short("on", "DeviceStatus"),
                            short("onAgain", "DeviceStatus")
                        )
                    )
                )
        }

        @Test
        fun `of the same rejection, which do not take the command`() {
            kotlin("""
                internal class Handler : AbstractEventReactor() {
                    @React
                    fun on(rejection: StandardRejections.EntityAlreadyArchived): NoReaction =
                        NoReaction.getDefaultInstance()

                    @React
                    fun log(rejection: StandardRejections.EntityAlreadyArchived): NoReaction =
                        NoReaction.getDefaultInstance()
                }
                """).shouldBeRejected<DuplicateReceptorError>(
                    duplicateRejectionReceptors(
                        cls = handlerClass,
                        annotation = "React",
                        rejection = "EntityAlreadyArchived",
                        methods = listOf(
                            short("log", "EntityAlreadyArchived"),
                            short("on", "EntityAlreadyArchived")
                        )
                    )
                )
        }

        @Test
        fun `listing all of them in one error`() {
            kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun on(event: StatusReported) = Unit

                    @Subscribe
                    fun onAgain(event: StatusReported) = Unit

                    @Subscribe
                    fun log(event: StatusReported) = Unit
                }
                """).shouldBeRejected<DuplicateReceptorError>(
                    duplicateEventReceptors(
                        cls = handlerClass,
                        annotation = "Subscribe",
                        event = "StatusReported",
                        methods = listOf(
                            short("log", "StatusReported"),
                            short("on", "StatusReported"),
                            short("onAgain", "StatusReported")
                        )
                    )
                )
        }

        @Test
        fun `unless suppressed at one of them`() {
            java("""
                class Handler extends AbstractSubscriber {
                    @Subscribe
                    void on(StatusReported event) {
                    }

                    @SuppressWarnings("DuplicateReceptor")
                    @Subscribe
                    void onAgain(StatusReported event) {
                    }
                }
                """).shouldBeLeftToRuntime<DuplicateReceptorError>()
        }

        @Test
        fun `that follow one suppressing it`() {
            java("""
                class Handler extends AbstractSubscriber {
                    @SuppressWarnings("DuplicateReceptor")
                    @Subscribe
                    void on(StatusReported event) {
                    }

                    @Subscribe
                    void onAgain(StatusReported event) {
                    }

                    @Subscribe
                    void onOnceMore(StatusReported event) {
                    }
                }
                """).shouldBeReportedAs<DuplicateReceptorError>(
                    duplicateEventReceptors(
                        cls = handlerClass,
                        annotation = "Subscribe",
                        event = "StatusReported",
                        methods = listOf(
                            short("onAgain", "StatusReported"),
                            short("onOnceMore", "StatusReported")
                        )
                    )
                )
        }
    }

    @Nested inner class
    `accept receptors of the same message` {

        @Test
        fun `filtering it by different values of a field`() {
            kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun on(@Where(field = "status", equals = "ON") event: StatusReported) = Unit

                    @Subscribe
                    fun onOff(@Where(field = "status", equals = "OFF") event: StatusReported) =
                        Unit
                }
                """).shouldBeAccepted()
        }

        @Test
        fun `filtering it by different values at the receivers of extension functions`() {
            kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun @receiver:Where(field = "status", equals = "ON") StatusReported.on() =
                        Unit

                    @Subscribe
                    fun @receiver:Where(field = "status", equals = "OFF") StatusReported.onOff() =
                        Unit
                }
                """).shouldBeAccepted()
        }

        @Test
        fun `one filtering it, and one not`() {
            kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun on(@Where(field = "status", equals = "ON") event: StatusReported) = Unit

                    @Subscribe
                    fun onAny(event: StatusReported) = Unit
                }
                """).shouldBeAccepted()
        }

        @Test
        fun `being a rejection of different commands`() {
            kotlin("""
                internal class Handler : AbstractEventReactor() {
                    @React
                    fun on(
                        rejection: StandardRejections.EntityAlreadyArchived,
                        command: RegisterDevice
                    ): NoReaction = NoReaction.getDefaultInstance()

                    @React
                    fun on(
                        rejection: StandardRejections.EntityAlreadyArchived,
                        command: ReportStatus
                    ): NoReaction = NoReaction.getDefaultInstance()
                }
                """).shouldBeAccepted()
        }

        @Test
        fun `in states of different entities`() {
            kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun on(state: DeviceStatus) = Unit

                    @Subscribe
                    fun on(state: Device) = Unit
                }
                """).shouldBeAccepted()
        }
    }

    @Nested inner class
    `reject receptors filtering the same message by different fields` {

        @Test
        fun `in Kotlin`() {
            kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun on(@Where(field = "status", equals = "ON") event: StatusReported) = Unit

                    @Subscribe
                    fun onDevice(
                        @Where(field = "device.uuid", equals = "42") event: StatusReported
                    ) = Unit
                }
                """).shouldBeRejected<HandlerFieldFilterClashError>(
                    clash(method("on", "StatusReported"), method("onDevice", "StatusReported"))
                ) shouldContain "The subscriber class `$handlerClass` would fail at runtime" +
                    " with `HandlerFieldFilterClashError`."
        }

        @Test
        fun `in Java`() {
            java("""
                class Handler extends AbstractEventReactor {
                    @React
                    NoReaction on(@Where(field = "status", equals = "ON") StatusReported event) {
                        return NoReaction.getDefaultInstance();
                    }

                    @React
                    NoReaction onDevice(
                            @Where(field = "device.uuid", equals = "42") StatusReported event) {
                        return NoReaction.getDefaultInstance();
                    }
                }
                """).shouldBeRejected<HandlerFieldFilterClashError>(
                    clash(method("on", "StatusReported"), method("onDevice", "StatusReported"))
                )
        }

        @Test
        fun `being rejections of different commands`() {
            // The runtime parses the value of `entity_id.value` before it finds the clash.
            StringifierRegistry.instance().register(ByteStringStringifier, ByteString::class.java)
            kotlin("""
                internal class Handler : AbstractEventReactor() {
                    @React
                    fun on(
                        @Where(field = "entity_id.type_url", equals = "a")
                        rejection: StandardRejections.EntityAlreadyArchived,
                        command: RegisterDevice
                    ): NoReaction = NoReaction.getDefaultInstance()

                    @React
                    fun on(
                        @Where(field = "entity_id.value", equals = "b")
                        rejection: StandardRejections.EntityAlreadyArchived,
                        command: ReportStatus
                    ): NoReaction = NoReaction.getDefaultInstance()
                }
                """).shouldBeRejected<HandlerFieldFilterClashError>(
                    clash(
                        method("on", "EntityAlreadyArchived", "RegisterDevice"),
                        method("on", "EntityAlreadyArchived", "ReportStatus")
                    )
                )
        }

        @Test
        fun `that follow one suppressing the clash`() {
            kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Suppress("ReceptorFilterClash")
                    @Subscribe
                    fun on(@Where(field = "status", equals = "ON") event: StatusReported) = Unit

                    @Subscribe
                    fun onDevice(
                        @Where(field = "device.uuid", equals = "42") event: StatusReported
                    ) = Unit

                    @Subscribe
                    fun onOff(@Where(field = "status", equals = "OFF") event: StatusReported) =
                        Unit
                }
                """).shouldBeReportedAs<HandlerFieldFilterClashError>(
                    filterClash(
                        cls = handlerClass,
                        first = method("onDevice", "StatusReported"),
                        second = method("onOff", "StatusReported")
                    )
                )
        }

        @Test
        fun `unless suppressed at the class`() {
            kotlin("""
                @Suppress("ReceptorFilterClash")
                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun on(@Where(field = "status", equals = "ON") event: StatusReported) = Unit

                    @Subscribe
                    fun onDevice(
                        @Where(field = "device.uuid", equals = "42") event: StatusReported
                    ) = Unit
                }
                """).shouldBeLeftToRuntime<HandlerFieldFilterClashError>()
        }
    }

    @Nested inner class
    `name a nested class as in the sources when reporting` {

        private val nestedClass = "$handlerClass.Nested"

        /**
         * Asserts that both the processor and the runtime reject the `Nested` class
         * with the given text, the runtime with the error of the given type.
         */
        private inline fun <reified E : ModelError> SourceFile.shouldBeRejectedWith(text: String) {
            val result = compile(this)
            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce text
            val error = shouldThrow<E> { buildModel("$handlerClass\$Nested") }
            error.messageWithSourceNames shouldBe text
        }

        @Test
        fun `an argument filter`() {
            kotlin("""
                internal class Handler {
                    class Nested : AbstractSubscriber() {
                        @Subscribe
                        fun on(
                            @Where(field = "id.uuid", equals = "0") state: DeviceStatus
                        ) = Unit
                    }
                }
                """).shouldBeRejectedWith<ModelError>(
                    filteredStateSubscriber(
                        cls = nestedClass,
                        state = "DeviceStatus",
                        method = short("on", "DeviceStatus"),
                        field = "id.uuid",
                        value = "0"
                    )
                )
        }

        @Test
        fun `duplicate receptors`() {
            kotlin("""
                internal class Handler {
                    class Nested : AbstractSubscriber() {
                        @Subscribe
                        fun on(event: StatusReported) = Unit

                        @Subscribe
                        fun onReported(event: StatusReported) = Unit
                    }
                }
                """).shouldBeRejectedWith<DuplicateReceptorError>(
                    duplicateEventReceptors(
                        cls = nestedClass,
                        annotation = "Subscribe",
                        event = "StatusReported",
                        methods = listOf(
                            short("on", "StatusReported"),
                            short("onReported", "StatusReported")
                        )
                    )
                )
        }

        @Test
        fun `clashing filters`() {
            val result = compile(kotlin("""
                internal class Handler {
                    class Nested : AbstractSubscriber() {
                        @Subscribe
                        fun on(
                            @Where(field = "status", equals = "ON") event: StatusReported
                        ) = Unit

                        @Subscribe
                        fun onDevice(
                            @Where(field = "device.uuid", equals = "42") event: StatusReported
                        ) = Unit
                    }
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce filterClash(
                cls = nestedClass,
                first = "$nestedClass.on(StatusReported)",
                second = "$nestedClass.onDevice(StatusReported)"
            )
        }
    }
}
