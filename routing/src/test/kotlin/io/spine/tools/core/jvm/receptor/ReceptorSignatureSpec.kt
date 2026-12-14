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
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.assertions.withClue
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldContainOnlyOnce
import io.kotest.matchers.string.shouldNotContain
import io.spine.logging.testing.ConsoleTap
import io.spine.server.command.AbstractAssignee
import io.spine.server.command.AbstractCommander
import io.spine.server.command.model.AssigneeClass.asCommandAssigneeClass
import io.spine.server.command.model.CommanderClass.asCommanderClass
import io.spine.server.event.AbstractEventReactor
import io.spine.server.event.AbstractSubscriber
import io.spine.server.event.model.EventReactorClass.asReactorClass
import io.spine.server.event.model.EventSubscriberClass.asEventSubscriberClass
import io.spine.server.model.ModelError
import io.spine.server.model.SignatureMismatchException
import io.spine.tools.core.jvm.receptor.given.SourceGeneratingProvider
import io.spine.tools.core.jvm.routing.processor.compileSilently
import io.spine.tools.core.jvm.routing.processor.javaFile
import io.spine.tools.core.jvm.routing.processor.kotlinFile
import io.spine.tools.core.jvm.routing.processor.newCompilation
import java.lang.System.lineSeparator
import org.intellij.lang.annotations.Language
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * Checks that [ReceptorPlacementProcessor] reports the receptors with the signatures
 * that the runtime rejects, and only those.
 *
 * Each test compiles a class named `Handler` with the processor, and then passes the same
 * class, compiled without the processor, to the runtime. The runtime must come to
 * the same conclusion, and the error of the processor must contain its text.
 */
@OptIn(ExperimentalCompilerApi::class) // For `KotlinCompilation` and its results.
@DisplayName("`ReceptorPlacementProcessor` should")
internal class ReceptorSignatureSpec {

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
            "io.spine.base.CommandMessage",
            "io.spine.base.EventMessage",
            "io.spine.core.CommandContext",
            "io.spine.core.ContractFor",
            "io.spine.core.EventContext",
            "io.spine.core.Subscribe",
            "io.spine.given.devices.commands.RegisterDevice",
            "io.spine.given.devices.commands.ReportStatus",
            "io.spine.given.devices.events.DeviceRegistered",
            "io.spine.given.devices.events.StatusReported",
            "io.spine.server.command.AbstractAssignee",
            "io.spine.server.command.AbstractCommander",
            "io.spine.server.command.Assign",
            "io.spine.server.command.Command",
            "io.spine.server.command.DoNothing",
            "io.spine.server.event.AbstractEventReactor",
            "io.spine.server.event.AbstractSubscriber",
            "io.spine.server.event.NoReaction",
            "io.spine.server.event.React",
            "io.spine.server.entity.rejection.EntityAlreadyArchived",
            "io.spine.server.entity.rejection.StandardRejections",
            "io.spine.server.tuple.Pair",
            "java.util.Optional"
        )

        /**
         * Tells that the return type is wrong, as the runtime does.
         */
        private fun wrongResult(annotation: String) =
            " - Error: The return type does not match the constraints set for" +
                    " `@$annotation`-annotated method."

        /**
         * Tells that the parameters are wrong, as the runtime does.
         */
        private fun typeParameters(vararg names: String): String {
            val list = names.joinToString { "`$it`" }
            val declares =
                if (names.size == 1) "the type parameter $list" else "type parameters $list"
            return " - Error: The method declares $declares." +
                    " Receptors cannot have type parameters."
        }

        private fun defaultValues(vararg names: String): String {
            val list = names.joinToString { "`$it`" }
            val declares = if (names.size == 1) {
                "the parameter $list with a default value"
            } else {
                "the parameters $list with default values"
            }
            return " - Error: The function declares $declares." +
                    " Receptors cannot have parameters with default values."
        }

        private fun wrongParameters(annotation: String) =
            " - Error: Invalid parameter types. Please refer to the documentation of" +
                    " `@$annotation` for allowed types of parameters."

        /**
         * Tells that the access modifier is not a recommended one, as the runtime does.
         */
        private fun wrongModifier(modifier: String, annotation: String) =
            " - Warning: The access modifier is $modifier. We recommend it to be one of:" +
                    " package-private, `internal`, `protected` with `@Override`." +
                    " Please refer to the documentation of `@$annotation` for details."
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
    private fun SourceFile.buildModel() {
        val result = newCompilation()
            .apply { sources = listOf(this@buildModel) }
            .compileSilently()
        result.shouldCompile()
        val cls = result.classLoader.loadClass(handlerClass)
        when {
            AbstractAssignee::class.java.isAssignableFrom(cls) ->
                asCommandAssigneeClass(cls.asSubclass(AbstractAssignee::class.java))
            AbstractCommander::class.java.isAssignableFrom(cls) ->
                asCommanderClass(cls.asSubclass(AbstractCommander::class.java))
            AbstractEventReactor::class.java.isAssignableFrom(cls) ->
                asReactorClass(cls.asSubclass(AbstractEventReactor::class.java))
            else ->
                asEventSubscriberClass(cls.asSubclass(AbstractSubscriber::class.java))
        }
    }

    /**
     * Asserts that both the processor and the runtime reject the class with the given problems,
     * using the same text.
     *
     * @return the messages of the compilation.
     */
    private fun SourceFile.shouldBeRejected(vararg problems: String): String {
        val result = compile(this)
        withClue(result.messages) {
            result.exitCode shouldBe COMPILATION_ERROR
        }
        val runtimeText = shouldThrow<SignatureMismatchException> { buildModel() }
            .message.shouldNotBeNull()
        runtimeText.lines().drop(1) shouldBe problems.toList()
        result.messages shouldContainOnlyOnce runtimeText
        return result.messages
    }

    /**
     * Asserts that both the processor and the runtime accept the class.
     *
     * @return the messages of the compilation.
     */
    private fun SourceFile.shouldBeAccepted(): String {
        val result = compile(this)
        result.shouldCompile()
        shouldNotThrowAny { buildModel() }
        return result.messages
    }

    private fun JvmCompilationResult.shouldCompile() {
        withClue(messages) {
            exitCode shouldBe OK
        }
    }

    @Nested inner class
    `name the runtime failure` {

        @Test
        fun `of a Kotlin function`() {
            val messages = kotlin("""
                internal class Handler : AbstractEventReactor() {
                    @React
                    fun on(event: StatusReported) = Unit
                }
                """).shouldBeRejected(wrongResult("React"))

            messages shouldContain
                    "The method `$handlerClass.on(StatusReported)` is declared with an issue:"
            messages shouldContain "Any event reactor class with this function would fail" +
                    " at runtime with `SignatureMismatchException`."
        }

        @Test
        fun `of a Java method`() {
            val messages = java("""
                class Handler extends AbstractEventReactor {
                    @React
                    void on(StatusReported event) {
                    }
                }
                """).shouldBeRejected(wrongResult("React"))

            messages shouldContain "Any event reactor class with this method would fail" +
                    " at runtime with `SignatureMismatchException`."
        }
    }

    @Test
    fun `list all the problems of a receptor in one error`() {
        java("""
            class Handler extends AbstractEventReactor {
                @React
                public void on(RegisterDevice command) throws java.io.IOException {
                }
            }
            """).shouldBeRejected(
            wrongResult("React"),
            wrongParameters("React"),
            " - Error: The method throws `java.io.IOException`." +
                    " Throwing is not allowed for this kind of methods.",
            wrongModifier("public", "React")
        )
    }

    @Nested inner class
    `report wrong parameters` {

        @Test
        fun `of '@Assign' taking an event`() {
            kotlin("""
                internal class Handler : AbstractAssignee() {
                    @Assign
                    fun handle(event: StatusReported): StatusReported = event
                }
                """).shouldBeRejected(wrongParameters("Assign"))
        }

        @Test
        fun `of '@Assign' taking the context of an event`() {
            java("""
                class Handler extends AbstractAssignee {
                    @Assign
                    StatusReported handle(ReportStatus command, EventContext context) {
                        return StatusReported.getDefaultInstance();
                    }
                }
                """).shouldBeRejected(wrongParameters("Assign"))
        }

        @Test
        fun `of '@Command' reacting to an event with a command`() {
            kotlin("""
                internal class Handler : AbstractCommander() {
                    @Command
                    fun on(
                        event: StandardRejections.EntityAlreadyArchived,
                        command: ReportStatus
                    ): RegisterDevice = RegisterDevice.getDefaultInstance()
                }
                """).shouldBeRejected(wrongParameters("Command"))
        }

        @Test
        fun `of '@React' taking an interface`() {
            java("""
                class Handler extends AbstractEventReactor {
                    @React
                    NoReaction on(EventMessage event) {
                        return NoReaction.getDefaultInstance();
                    }
                }
                """).shouldBeRejected(wrongParameters("React"))
        }

        @Test
        fun `of '@React' taking a type variable bound by an interface`() {
            kotlin("""
                internal class Handler : AbstractEventReactor() {
                    @React
                    fun <E : EventMessage> on(event: E): NoReaction =
                        NoReaction.getDefaultInstance()
                }
                """).shouldBeRejected(typeParameters("E"), wrongParameters("React"))
        }

        @Test
        fun `of '@React' taking an entity state`() {
            kotlin("""
                internal class Handler : AbstractEventReactor() {
                    @React
                    fun on(state: DeviceStatus): NoReaction = NoReaction.getDefaultInstance()
                }
                """).shouldBeRejected(wrongParameters("React"))
        }

        @Test
        fun `of '@Subscribe' taking an event with the context of a command`() {
            java("""
                class Handler extends AbstractSubscriber {
                    @Subscribe
                    void on(StatusReported event, CommandContext context) {
                    }
                }
                """).shouldBeRejected(wrongParameters("Subscribe"))
        }

        @Test
        fun `of '@Subscribe' taking nothing`() {
            kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun on() = Unit
                }
                """).shouldBeRejected(wrongParameters("Subscribe"))
        }

        @Test
        fun `of '@Subscribe' taking a type variable with no bounds`() {
            val source = java("""
                class Handler extends AbstractSubscriber {
                    @Subscribe
                    <T> void on(T event) {
                    }
                }
                """)
            val result = compile(source)

            result.exitCode shouldBe COMPILATION_ERROR
            val problems = typeParameters("T") + lineSeparator() +
                    wrongParameters("Subscribe")
            result.messages shouldContainOnlyOnce problems
            shouldThrow<SignatureMismatchException> { source.buildModel() }
                .message shouldContain problems
        }

        @Test
        fun `of '@Subscribe' taking a variable number of values after an event`() {
            kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun on(event: StatusReported, vararg codes: String) = Unit
                }
                """).shouldBeRejected(wrongParameters("Subscribe"))
        }

        @Test
        fun `of '@Subscribe' taking a variable number of primitives after an event`() {
            val messages = kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun on(event: StatusReported, vararg codes: Int) = Unit
                }
                """).shouldBeRejected(wrongParameters("Subscribe"))
            messages shouldContain "`$handlerClass.on(StatusReported, int[])`"
        }

        @Test
        fun `of '@Subscribe' taking a variable number of events`() {
            val kotlinSource = kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun on(vararg events: StatusReported) = Unit
                }
                """)
            val javaSource = java("""
                class Handler extends AbstractSubscriber {
                    @Subscribe
                    void on(StatusReported... events) {
                    }
                }
                """)
            listOf(kotlinSource, javaSource).forEach { source ->
                val result = compile(source)

                result.exitCode shouldBe COMPILATION_ERROR
                result.messages shouldContain wrongParameters("Subscribe")
                shouldThrow<SignatureMismatchException> { source.buildModel() }
            }
        }
    }

    @Nested inner class
    `accept the parameters` {

        @Test
        fun `of '@Assign'`() {
            kotlin("""
                internal class Handler : AbstractAssignee() {
                    @Assign
                    fun handle(command: RegisterDevice): DeviceRegistered =
                        DeviceRegistered.getDefaultInstance()

                    @Assign
                    fun handle(command: ReportStatus, context: CommandContext): StatusReported =
                        StatusReported.getDefaultInstance()
                }
                """).shouldBeAccepted()
        }

        @Test
        fun `of '@React' to a rejection`() {
            java("""
                class Handler extends AbstractEventReactor {
                    @React
                    NoReaction on(StandardRejections.EntityAlreadyArchived rejection,
                                  ReportStatus command,
                                  CommandContext context) {
                        return NoReaction.getDefaultInstance();
                    }

                    @React
                    NoReaction on(StandardRejections.EntityAlreadyDeleted rejection,
                                  CommandContext context) {
                        return NoReaction.getDefaultInstance();
                    }

                    @React
                    NoReaction on(StatusReported event, EventContext context) {
                        return NoReaction.getDefaultInstance();
                    }
                }
                """).shouldBeAccepted()
        }

        @Test
        fun `of '@Subscribe' to an entity state`() {
            kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun on(state: DeviceStatus, context: EventContext) = Unit
                }
                """).shouldBeAccepted()
        }

        @Test
        fun `given via a type alias which does not use its parameter`() {
            kotlin("""
                private typealias Reported<T> = StatusReported

                @JvmInline
                value class Report(val event: StatusReported)

                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun on(event: Reported<Report>) = Unit
                }
                """).shouldBeAccepted()
        }

        @Test
        fun `given as the receiver of an extension function`() {
            kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun StatusReported.on(context: EventContext) = Unit
                }
                """).shouldBeAccepted()
        }

        @Test
        fun `given via a type alias`() {
            kotlin("""
                private typealias Reported = StatusReported

                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun on(event: Reported) = Unit
                }
                """).shouldBeAccepted()
        }
    }

    @Nested inner class
    `report a wrong result` {

        @Test
        fun `of '@Assign' returning a command`() {
            kotlin("""
                internal class Handler : AbstractAssignee() {
                    @Assign
                    fun handle(command: ReportStatus): ReportStatus = command
                }
                """).shouldBeRejected(wrongResult("Assign"))
        }

        @Test
        fun `of '@Assign' returning 'Optional'`() {
            java("""
                class Handler extends AbstractAssignee {
                    @Assign
                    Optional<StatusReported> handle(ReportStatus command) {
                        return Optional.empty();
                    }
                }
                """).shouldBeRejected(wrongResult("Assign"))
        }

        @Test
        fun `of '@Assign' returning an ignored event`() {
            kotlin("""
                internal class Handler : AbstractAssignee() {
                    @Assign
                    fun handle(command: ReportStatus): NoReaction =
                        NoReaction.getDefaultInstance()
                }
                """).shouldBeRejected(wrongResult("Assign"))
        }

        @Test
        fun `of '@Assign' returning an ignored event in a tuple`() {
            java("""
                class Handler extends AbstractAssignee {
                    @Assign
                    Pair<StatusReported, Optional<NoReaction>> handle(ReportStatus command) {
                        return null;
                    }
                }
                """).shouldBeRejected(wrongResult("Assign"))
        }

        @Test
        fun `of '@Command' substituting a command with an ignored one`() {
            kotlin("""
                internal class Handler : AbstractCommander() {
                    @Command
                    fun handle(command: ReportStatus): List<DoNothing> = listOf()
                }
                """).shouldBeRejected(wrongResult("Command"))
        }

        @Test
        fun `of '@Command' substituting a command with an optional one`() {
            java("""
                class Handler extends AbstractCommander {
                    @Command
                    Optional<RegisterDevice> handle(ReportStatus command) {
                        return Optional.empty();
                    }
                }
                """).shouldBeRejected(wrongResult("Command"))
        }

        @Test
        fun `of '@Command' reacting with an event`() {
            kotlin("""
                internal class Handler : AbstractCommander() {
                    @Command
                    fun on(event: StatusReported): StatusReported = event
                }
                """).shouldBeRejected(wrongResult("Command"))
        }

        @Test
        fun `of '@React' returning a rejection`() {
            kotlin("""
                internal class Handler : AbstractEventReactor() {
                    @React
                    fun on(event: StatusReported): StandardRejections.EntityAlreadyArchived =
                        StandardRejections.EntityAlreadyArchived.getDefaultInstance()
                }
                """).shouldBeRejected(wrongResult("React"))
        }

        @Test
        fun `of '@React' returning a list of rejections`() {
            java("""
                class Handler extends AbstractEventReactor {
                    @React
                    java.util.List<StandardRejections.EntityAlreadyArchived>
                    on(StatusReported event) {
                        return java.util.List.of();
                    }
                }
                """).shouldBeRejected(wrongResult("React"))
        }

        @Test
        fun `of '@React' returning a tuple with a command`() {
            kotlin("""
                internal class Handler : AbstractEventReactor() {
                    @React
                    fun on(event: StatusReported): Pair<StatusReported, ReportStatus> =
                        TODO()
                }
                """).shouldBeRejected(wrongResult("React"))
        }

        @Test
        fun `of '@React' returning a raw list`() {
            java("""
                class Handler extends AbstractEventReactor {
                    @React
                    @SuppressWarnings("rawtypes")
                    java.util.List on(StatusReported event) {
                        return java.util.List.of();
                    }
                }
                """).shouldBeRejected(wrongResult("React"))
        }

        @Test
        fun `of '@React' returning a list of a wildcard with no upper bound`() {
            java("""
                class Handler extends AbstractEventReactor {
                    @React
                    java.util.List<? super StatusReported> on(StatusReported event) {
                        return java.util.List.of();
                    }
                }
                """).shouldBeRejected(wrongResult("React"))
        }

        @Test
        fun `of '@React' returning a list with a star projection`() {
            kotlin("""
                internal class Handler : AbstractEventReactor() {
                    @React
                    fun on(event: StatusReported): List<*> = listOf(event)
                }
                """).shouldBeRejected(wrongResult("React"))
        }

        @Test
        fun `of '@React' returning an array`() {
            kotlin("""
                internal class Handler : AbstractEventReactor() {
                    @React
                    fun on(event: StatusReported): Array<StatusReported> = arrayOf(event)
                }
                """).shouldBeRejected(wrongResult("React"))
        }

        /**
         * A class with no type parameters has no elements for the runtime, so it matches
         * the rule that prohibits rejections.
         */
        @Test
        fun `of '@React' returning an iterable class with no type parameters`() {
            kotlin("""
                internal class Reactions : ArrayList<NoReaction>()

                internal class Handler : AbstractEventReactor() {
                    @React
                    fun on(event: StatusReported): Reactions = Reactions()
                }
                """).shouldBeRejected(wrongResult("React"))
        }

        @Test
        fun `of '@Subscribe' returning a value`() {
            java("""
                class Handler extends AbstractSubscriber {
                    @Subscribe
                    NoReaction on(StatusReported event) {
                        return NoReaction.getDefaultInstance();
                    }
                }
                """).shouldBeRejected(wrongResult("Subscribe"))
        }

        @Test
        fun `of '@Subscribe' returning nullable 'Unit'`() {
            kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun on(event: StatusReported): Unit? = null
                }
                """).shouldBeRejected(wrongResult("Subscribe"))
        }

        @Test
        fun `of '@Subscribe' returning nullable 'Unit' via a type alias`() {
            kotlin("""
                private typealias Done = Unit

                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun on(event: StatusReported): Done? = null
                }
                """).shouldBeRejected(wrongResult("Subscribe"))
        }

        @Test
        fun `given via a type alias with a projection`() {
            kotlin("""
                private typealias Some<T> = MutableList<out T>

                internal class Handler : AbstractEventReactor() {
                    @React
                    internal fun on(event: StatusReported): Some<ReportStatus> =
                        mutableListOf()
                }
                """).shouldBeRejected(wrongResult("React"))
        }

        @Test
        fun `of '@Subscribe' returning 'Unit' in Java`() {
            java("""
                class Handler extends AbstractSubscriber {
                    @Subscribe
                    kotlin.Unit on(StatusReported event) {
                        return kotlin.Unit.INSTANCE;
                    }
                }
                """).shouldBeRejected(wrongResult("Subscribe"))
        }

        @Test
        fun `of '@Subscribe' returning a type variable bound by 'Unit'`() {
            kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Suppress("FINAL_UPPER_BOUND", "UNCHECKED_CAST")
                    @Subscribe
                    fun <U : Unit> on(event: StatusReported): U = Unit as U
                }
                """).shouldBeRejected(typeParameters("U"), wrongResult("Subscribe"))
        }

        @Test
        fun `and wrong parameters of a suspending function`() {
            val source = kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    suspend fun on(event: StatusReported) = Unit
                }
                """)
            val result = compile(source)

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContain wrongResult("Subscribe")
            result.messages shouldContain wrongParameters("Subscribe")
            shouldThrow<SignatureMismatchException> { source.buildModel() }
        }
    }

    @Nested inner class
    `accept the result` {

        @Test
        fun `of '@Subscribe' overriding a function with a generic result`() {
            // The function is compiled to a `void` method and a synthetic bridge method,
            // which returns `Object` and is skipped by the runtime.
            kotlin("""
                abstract class Base<R> : AbstractSubscriber() {
                    abstract fun on(event: StatusReported): R
                }

                internal class Handler : Base<Unit>() {
                    @Subscribe
                    override fun on(event: StatusReported) = Unit
                }
                """).shouldBeAccepted()
        }

        @Test
        fun `of '@Assign'`() {
            kotlin("""
                internal class Handler : AbstractAssignee() {
                    @Assign
                    fun handle(
                        command: RegisterDevice
                    ): Pair<DeviceRegistered, Optional<StatusReported>> = TODO()

                    @Assign
                    fun handle(command: ReportStatus): List<EventMessage> = listOf()
                }
                """).shouldBeAccepted()
        }

        @Test
        fun `of '@Assign' being an iterable class with no type parameters`() {
            kotlin("""
                internal class Reports : ArrayList<StatusReported>()

                internal class Handler : AbstractAssignee() {
                    @Assign
                    fun handle(command: ReportStatus): Reports = Reports()
                }
                """).shouldBeAccepted()
        }

        @Test
        fun `of '@Command'`() {
            java("""
                class Handler extends AbstractCommander {
                    @Command
                    RegisterDevice handle(ReportStatus command) {
                        return RegisterDevice.getDefaultInstance();
                    }

                    @Command
                    Optional<RegisterDevice> on(StatusReported event) {
                        return Optional.empty();
                    }

                    @Command
                    DoNothing on(DeviceRegistered event) {
                        return DoNothing.getDefaultInstance();
                    }
                }
                """).shouldBeAccepted()
        }

        @Test
        fun `of '@React'`() {
            java("""
                class Handler extends AbstractEventReactor {
                    @React
                    Iterable<? extends EventMessage> on(StatusReported event) {
                        return java.util.List.of();
                    }

                    @React
                    Optional<NoReaction> on(DeviceRegistered event) {
                        return Optional.empty();
                    }
                }
                """).shouldBeAccepted()
        }

        @Test
        fun `having a star projection of a type parameter bound by an event`() {
            kotlin("""
                internal class Reactions<E : EventMessage> : ArrayList<E>()

                internal class Handler : AbstractEventReactor() {
                    @React
                    fun on(event: StatusReported): Reactions<*> = Reactions<StatusReported>()
                }
                """).shouldBeAccepted()
        }

        @Test
        fun `given via a generic type alias`() {
            kotlin("""
                private typealias Maybe<A, B> = Pair<B, Optional<A>>

                private typealias Reports = Maybe<StatusReported, DeviceRegistered>

                internal class Handler : AbstractEventReactor() {
                    @React
                    internal fun on(event: StatusReported): Reports = TODO()
                }
                """).shouldBeAccepted()
        }

        @Test
        fun `given via a type alias which passes its parameters to another one`() {
            kotlin("""
                private typealias Maybe<A, B> = Pair<B, Optional<A>>

                private typealias Flip<A, B> = Maybe<B, A>

                internal class Handler : AbstractEventReactor() {
                    @React
                    internal fun on(
                        event: StatusReported
                    ): Flip<StatusReported, DeviceRegistered> = TODO()
                }
                """).shouldBeAccepted()
        }

        @Test
        fun `given via a type alias with a projection`() {
            kotlin("""
                private typealias Some<T> = MutableList<out T>

                internal class Handler : AbstractEventReactor() {
                    @React
                    internal fun on(event: StatusReported): Some<StatusReported> =
                        mutableListOf(event)
                }
                """).shouldBeAccepted()
        }

        @Test
        fun `given via a type alias taking a star projection`() {
            kotlin("""
                internal class Reactions<E : EventMessage> : ArrayList<E>()

                private typealias Some<T> = Reactions<out T>

                internal class Handler : AbstractEventReactor() {
                    @React
                    internal fun on(event: StatusReported): Some<*> = Reactions<StatusReported>()
                }
                """).shouldBeAccepted()
        }

        @Test
        fun `given via a type alias with a star projection`() {
            kotlin("""
                internal class Reactions<E : EventMessage, T> : ArrayList<E>()

                private typealias Some<T> = Reactions<*, T>

                internal class Handler : AbstractEventReactor() {
                    @React
                    internal fun on(event: StatusReported): Some<StatusReported> =
                        Reactions<StatusReported, StatusReported>()
                }
                """).shouldBeAccepted()
        }

        @Test
        fun `having a type alias as its element`() {
            kotlin("""
                private typealias Reported = StatusReported

                internal class Handler : AbstractEventReactor() {
                    @React
                    internal fun on(event: StatusReported): Optional<Reported> =
                        Optional.of(event)
                }
                """).shouldBeAccepted()
        }

        @Test
        fun `deriving from a type alias`() {
            kotlin("""
                private typealias Signal = EventMessage

                internal interface DeviceEvent : Signal

                internal class Handler : AbstractEventReactor() {
                    @React
                    fun on(event: StatusReported): Optional<DeviceEvent> = Optional.empty()
                }
                """).shouldBeAccepted()
        }
    }

    @Nested inner class
    `report a prohibited exception` {

        @Test
        fun `in the 'throws' clause`() {
            java("""
                class Handler extends AbstractAssignee {
                    static class Failure extends Exception {
                    }

                    @Assign
                    StatusReported handle(ReportStatus command)
                            throws EntityAlreadyArchived, Failure, Throwable {
                        return StatusReported.getDefaultInstance();
                    }
                }
                """).shouldBeRejected(
                " - Error: The method throws `$handlerClass${'$'}Failure`, `java.lang.Throwable`." +
                        " Only `io.spine.base.RejectionThrowable` is allowed for this kind" +
                        " of methods."
            )
        }

        @Test
        fun `in '@Throws'`() {
            kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    @Throws(IllegalStateException::class)
                    fun on(event: StatusReported) = Unit
                }
                """).shouldBeRejected(
                " - Error: The method throws `java.lang.IllegalStateException`." +
                        " Throwing is not allowed for this kind of methods."
            )
        }

        @Test
        fun `declared in the default package`() {
            val result = compile(kotlinFile("Handler", """
                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.AbstractSubscriber

                internal class Handler : AbstractSubscriber() {
                    class Failure : Exception()

                    @Subscribe
                    @Throws(Failure::class)
                    fun on(event: StatusReported) = Unit
                }
                """.trimIndent()))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContain "Handler\$Failure"
        }

        @Test
        fun `in '@Throws' imported under another name`() {
            kotlinFile("Handler", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.AbstractSubscriber
                import java.io.IOException
                import kotlin.jvm.Throws as Raises

                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    @Raises(IOException::class)
                    fun on(event: StatusReported) = Unit
                }
                """.trimIndent()).shouldBeRejected(
                " - Error: The method throws `java.io.IOException`." +
                        " Throwing is not allowed for this kind of methods."
            )
        }

        @Test
        fun `in the common '@Throws' imported under another name`() {
            kotlinFile("Handler", """
                package io.spine.given.devices

                import io.spine.core.Subscribe
                import io.spine.given.devices.events.StatusReported
                import io.spine.server.event.AbstractSubscriber
                import java.io.IOException
                import kotlin.Throws as Raises

                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    @Raises(IOException::class)
                    fun on(event: StatusReported) = Unit
                }
                """.trimIndent()).shouldBeRejected(
                " - Error: The method throws `java.io.IOException`." +
                        " Throwing is not allowed for this kind of methods."
            )
        }

        @Test
        fun `being a rejection, if the receptor reacts to an event`() {
            kotlin("""
                internal class Handler : AbstractCommander() {
                    @Command
                    @Throws(EntityAlreadyArchived::class)
                    fun on(event: StatusReported): ReportStatus =
                        ReportStatus.getDefaultInstance()
                }
                """).shouldBeRejected(
                " - Error: The method throws" +
                        " `io.spine.server.entity.rejection.EntityAlreadyArchived`." +
                        " Throwing is not allowed for this kind of methods."
            )
        }
    }

    @Test
    fun `accept a rejection thrown by a receptor of a command`() {
        kotlin("""
            internal class Handler : AbstractAssignee() {
                @Assign
                @Throws(EntityAlreadyArchived::class)
                fun handle(command: ReportStatus): StatusReported =
                    StatusReported.getDefaultInstance()
            }
            """).shouldBeAccepted()
        java("""
            class Handler extends AbstractCommander {
                @Command
                RegisterDevice handle(ReportStatus command) throws EntityAlreadyArchived {
                    return RegisterDevice.getDefaultInstance();
                }
            }
            """).shouldBeAccepted()
    }

    @Nested inner class
    `warn about the access modifier` {

        @Test
        fun `'public' in Kotlin`() {
            val messages = kotlin("""
                class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun on(event: StatusReported) = Unit
                }
                """).shouldBeAccepted()

            messages shouldContain
                    "The method `$handlerClass.on(StatusReported)` is declared with an issue:"
            messages shouldContainOnlyOnce wrongModifier("public", "Subscribe")
            messages shouldNotContain "would fail at runtime"
        }

        @Test
        fun `'private' in Kotlin`() {
            val messages = kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    private fun on(event: StatusReported) = Unit
                }
                """).shouldBeAccepted()

            messages shouldContainOnlyOnce wrongModifier("`private`", "Subscribe")
        }

        @Test
        fun `'public' in Java, even if the class is package-private`() {
            val messages = java("""
                class Handler extends AbstractSubscriber {
                    @Subscribe
                    public void on(StatusReported event) {
                    }
                }
                """).shouldBeAccepted()

            messages shouldContainOnlyOnce wrongModifier("public", "Subscribe")
        }

        @Test
        fun `'private' in Java`() {
            val messages = java("""
                class Handler extends AbstractSubscriber {
                    @Subscribe
                    private void on(StatusReported event) {
                    }
                }
                """).shouldBeAccepted()

            messages shouldContainOnlyOnce wrongModifier("`private`", "Subscribe")
        }

        @Test
        fun `'protected' of a method which overrides nothing`() {
            val messages = java("""
                class Handler extends AbstractSubscriber {
                    @Subscribe
                    protected void on(StatusReported event) {
                    }
                }
                """).shouldBeAccepted()

            messages shouldContainOnlyOnce wrongModifier("`protected`", "Subscribe")
        }

        @Test
        fun `'protected' of a method which only overloads an inherited one`() {
            val messages = java("""
                abstract class Base extends AbstractSubscriber {
                    @ContractFor(handler = Subscribe.class)
                    protected void on(DeviceRegistered event) {
                    }

                    @ContractFor(handler = Subscribe.class)
                    protected void on(StatusReported event, EventContext context) {
                    }
                }

                class Handler extends Base {
                    @Subscribe
                    protected void on(StatusReported event) {
                    }
                }
                """).shouldBeAccepted()

            messages shouldContainOnlyOnce wrongModifier("`protected`", "Subscribe")
        }

        @Test
        fun `even if misplaced receptors are suppressed`() {
            val messages = kotlin("""
                @Suppress("MisplacedReceptorAnnotation")
                class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun on(event: StatusReported) = Unit
                }
                """).shouldBeAccepted()

            messages shouldContainOnlyOnce wrongModifier("public", "Subscribe")
        }
    }

    @Nested inner class
    `not warn about the access modifier` {

        @Test
        fun `'internal', given by the function or by its class`() {
            val ofFunction = kotlin("""
                class Handler : AbstractSubscriber() {
                    @Subscribe
                    internal fun on(event: StatusReported) = Unit
                }
                """)
            val ofClass = kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun on(event: StatusReported) = Unit
                }
                """)

            ofFunction.shouldBeAccepted() shouldNotContain "The access modifier is"
            ofClass.shouldBeAccepted() shouldNotContain "The access modifier is"
        }

        @Test
        fun `of a package-private method`() {
            java("""
                class Handler extends AbstractSubscriber {
                    @Subscribe
                    void on(StatusReported event) {
                    }
                }
                """).shouldBeAccepted() shouldNotContain "The access modifier is"
        }

        @Test
        fun `'protected' of a method which fulfills a contract`() {
            val kotlinSource = kotlin("""
                abstract class Base<E : EventMessage> : AbstractSubscriber() {
                    @ContractFor(handler = Subscribe::class)
                    protected abstract fun on(event: E)
                }

                class Handler : Base<StatusReported>() {
                    @Subscribe
                    override fun on(event: StatusReported) = Unit
                }
                """)
            val javaSource = java("""
                abstract class Base extends AbstractSubscriber {
                    @ContractFor(handler = Subscribe.class)
                    protected abstract void on(StatusReported event);
                }

                class Handler extends Base {
                    @Override
                    @Subscribe
                    protected void on(StatusReported event) {
                    }
                }
                """)

            kotlinSource.shouldBeAccepted() shouldNotContain "The access modifier is"
            javaSource.shouldBeAccepted() shouldNotContain "The access modifier is"
        }

        @Test
        fun `'protected' of a method which fulfills a contract under its JVM name`() {
            kotlin("""
                abstract class Base : AbstractSubscriber() {
                    @ContractFor(handler = Subscribe::class)
                    protected fun accept(event: EventMessage) = Unit
                }

                class Handler : Base() {
                    @JvmName("accept")
                    @Subscribe
                    protected fun on(event: StatusReported) = Unit
                }
                """).shouldBeAccepted() shouldNotContain "The access modifier is"
        }

        @Test
        fun `'protected' of a method which fulfills a contract for any type`() {
            java("""
                abstract class Base<E> extends AbstractSubscriber {
                    @ContractFor(handler = Subscribe.class)
                    protected abstract void on(E event);
                }

                class Handler extends Base<StatusReported> {
                    @Override
                    @Subscribe
                    protected void on(StatusReported event) {
                    }
                }
                """).shouldBeAccepted() shouldNotContain "The access modifier is"
        }
    }

    @Nested inner class
    `report type parameters` {

        @Test
        fun `of a parameter bound by a class`() {
            val source = kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Suppress("FINAL_UPPER_BOUND")
                    @Subscribe
                    fun <E : DeviceRegistered> on(event: E) = Unit
                }
                """)
            val result = compile(source)

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce typeParameters("E")
            result.messages shouldNotContain "Invalid parameter types"
            shouldThrow<SignatureMismatchException> { source.buildModel() }
                .message.shouldNotBeNull().lines().drop(1) shouldBe listOf(typeParameters("E"))
        }

        @Test
        fun `of a result which refers to itself`() {
            kotlin("""
                internal class Handler : AbstractEventReactor() {
                    @React
                    fun <E> on(event: StatusReported): List<E>
                        where E : EventMessage, E : Comparable<E> = listOf()
                }
                """).shouldBeRejected(typeParameters("E"))
        }

        @Test
        fun `of a result`() {
            kotlin("""
                internal class Handler : AbstractEventReactor() {
                    @React
                    fun <L : List<EventMessage>> on(event: DeviceRegistered): L = TODO()
                }
                """).shouldBeRejected(typeParameters("L"))
        }

        @Test
        fun `in the order of their declaration`() {
            java("""
                class Handler extends AbstractEventReactor {
                    @React
                    <E extends EventMessage, C> java.util.List<E> on(StatusReported event) {
                        return java.util.List.of();
                    }
                }
                """).shouldBeRejected(typeParameters("E", "C"))
        }

        @Test
        fun `but not those of the class`() {
            kotlin("""
                abstract class Base<E : EventMessage> : AbstractEventReactor() {
                    @ContractFor(handler = React::class)
                    protected abstract fun on(event: E): NoReaction
                }

                class Handler : Base<StatusReported>() {
                    @React
                    override fun on(event: StatusReported): NoReaction =
                        NoReaction.getDefaultInstance()
                }
                """).shouldBeAccepted()
        }
    }

    @Nested inner class
    `report a contract` {

        /**
         * Asserts that both the processor and the runtime reject the class because of
         * its contract, using the same text.
         */
        private fun SourceFile.shouldBreakContract(problem: String) {
            val result = compile(this)
            withClue(result.messages) {
                result.exitCode shouldBe COMPILATION_ERROR
            }
            val runtimeText = shouldThrow<ModelError> { buildModel() }
                .message.shouldNotBeNull()
            runtimeText shouldContain problem
            result.messages shouldContainOnlyOnce runtimeText
            result.messages shouldContain "would fail at runtime with `ModelError`."
            result.messages shouldNotContain "SignatureMismatchException"
        }

        @Test
        fun `which is not marked`() = kotlin("""
            abstract class Base : AbstractSubscriber() {
                protected open fun accept(event: EventMessage) = Unit
            }

            class Handler : Base() {
                @Subscribe
                protected fun accept(event: StatusReported) = Unit
            }
            """).shouldBreakContract("which is not marked with `@ContractFor`.")

        @Test
        fun `for another annotation`() = kotlin("""
            abstract class Base : AbstractSubscriber() {
                @ContractFor(handler = React::class)
                protected abstract fun accept(event: EventMessage): NoReaction
            }

            class Handler : Base() {
                @Subscribe
                protected fun accept(event: StatusReported) = Unit

                override fun accept(event: EventMessage): NoReaction =
                    NoReaction.getDefaultInstance()
            }
            """).shouldBreakContract("but is not marked with `@React`.")

        @Test
        fun `of an overriding function`() = kotlin("""
            abstract class Base : AbstractSubscriber() {
                protected open fun accept(event: StatusReported) = Unit
            }

            class Handler : Base() {
                @Subscribe
                override fun accept(event: StatusReported) = Unit
            }
            """).shouldBreakContract("which is not marked with `@ContractFor`.")

        @Test
        fun `taking an array`() = java("""
            abstract class Base extends AbstractSubscriber {
                protected void accept(EventMessage event, Integer[] codes, int[] numbers) {
                }
            }

            class Handler extends Base {
                @Subscribe
                protected void accept(StatusReported event, Integer[] codes, int[] numbers) {
                }
            }
            """).shouldBreakContract("which is not marked with `@ContractFor`.")

        @Test
        fun `naming the types of its parameters as the runtime does`() = kotlin("""
            abstract class Base : AbstractSubscriber() {
                protected open fun accept(
                    event: EventMessage,
                    count: Int,
                    limit: Int?,
                    numbers: IntArray,
                    codes: Array<Int>,
                    table: Array<IntArray>,
                    names: Array<Array<String>>,
                    anything: Array<*>,
                    failure: Throwable
                ) = Unit
            }

            class Handler : Base() {
                @Subscribe
                protected fun accept(
                    event: StatusReported,
                    count: Int,
                    limit: Int?,
                    numbers: IntArray,
                    codes: Array<Int>,
                    table: Array<IntArray>,
                    names: Array<Array<String>>,
                    anything: Array<*>,
                    failure: Throwable
                ) = Unit
            }
            """).shouldBreakContract("which is not marked with `@ContractFor`.")

        @Test
        fun `taking a variable number of primitives`() = kotlin("""
            abstract class Base : AbstractSubscriber() {
                protected open fun accept(event: EventMessage, vararg codes: Int) = Unit
            }

            class Handler : Base() {
                @Subscribe
                protected fun accept(event: StatusReported, vararg codes: Int) = Unit
            }
            """).shouldBreakContract("which is not marked with `@ContractFor`.")

        @Test
        fun `of an overload generated for default values`() = kotlin("""
            abstract class Base : AbstractSubscriber() {
                @JvmOverloads
                protected fun accept(event: EventMessage, flag: Boolean = false) = Unit
            }

            class Handler : Base() {
                @Subscribe
                protected fun accept(event: StatusReported) = Unit
            }
            """).shouldBreakContract("which is not marked with `@ContractFor`.")

        @Test
        fun `in Java`() = java("""
            abstract class Base extends AbstractSubscriber {
                protected void accept(EventMessage event) {
                }
            }

            class Handler extends Base {
                @Subscribe
                protected final void accept(StatusReported event) throws IllegalStateException {
                }
            }
            """).shouldBreakContract("which is not marked with `@ContractFor`.")

        @Test
        fun `even if the signature has errors`() = kotlin("""
            abstract class Base : AbstractSubscriber() {
                protected fun accept(event: EventMessage) = Unit
            }

            class Handler : Base() {
                @Subscribe
                protected fun accept(event: StatusReported): String = ""
            }
            """).shouldBreakContract("which is not marked with `@ContractFor`.")
    }

    @Nested inner class
    `reject a value class` {

        private val rule = " Receptors must take and return signal types directly," +
                " so that their contract is visible in their signatures."

        private fun shouldBeRejected(source: SourceFile, expected: String) {
            val result = compile(source)

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce expected + rule
            result.messages shouldNotContain "would fail at runtime"
            result.messages shouldNotContain "Invalid parameter types"
        }

        @Test
        fun `taken in place of a signal`() = shouldBeRejected(
            kotlin("""
                @JvmInline
                value class Report(val event: StatusReported)

                internal class Handler : AbstractSubscriber() {
                    @JvmName("on")
                    @Subscribe
                    fun on(report: Report) = Unit
                }
                """),
            "The function `$handlerClass.on(Report)` takes the value class" +
                    " `io.spine.given.devices.Report` in place of a signal."
        )

        @Test
        fun `returned in place of a signal`() = shouldBeRejected(
            kotlin("""
                @JvmInline
                value class Outcome(val event: StatusReported)

                internal class Handler : AbstractEventReactor() {
                    @React
                    fun on(event: DeviceRegistered): Outcome =
                        Outcome(StatusReported.getDefaultInstance())
                }
                """),
            "The function `$handlerClass.on(DeviceRegistered)` returns the value class" +
                    " `io.spine.given.devices.Outcome` in place of a signal."
        )

        @Test
        fun `which is nullable`() = shouldBeRejected(
            kotlin("""
                @JvmInline
                value class Report(val event: StatusReported)

                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun on(report: Report?) = Unit
                }
                """),
            "The function `$handlerClass.on(Report)` takes the value class" +
                    " `io.spine.given.devices.Report` in place of a signal."
        )

        @Test
        fun `in a type argument`() = shouldBeRejected(
            kotlin("""
                @JvmInline
                value class Outcome(val event: StatusReported)

                internal class Handler : AbstractEventReactor() {
                    @React
                    fun on(event: DeviceRegistered): List<Outcome> =
                        listOf(Outcome(StatusReported.getDefaultInstance()))
                }
                """),
            "The function `$handlerClass.on(DeviceRegistered)` returns the value class" +
                    " `io.spine.given.devices.Outcome` in place of a signal."
        )

        @Test
        fun `several of them, taken and returned`() = shouldBeRejected(
            kotlin("""
                @JvmInline
                value class Report(val event: StatusReported)

                @JvmInline
                value class Registration(val event: DeviceRegistered)

                @JvmInline
                value class Outcome(val event: StatusReported)

                internal class Handler : AbstractEventReactor() {
                    @React
                    fun on(report: Report, registration: Registration): Outcome =
                        Outcome(report.event)
                }
                """),
            "The function `$handlerClass.on(Report, Registration)` takes the value classes" +
                    " `io.spine.given.devices.Report`, `io.spine.given.devices.Registration`" +
                    " and returns the value class `io.spine.given.devices.Outcome`" +
                    " in place of signals."
        )

        @Test
        fun `declared with the deprecated modifier`() = shouldBeRejected(
            kotlin("""
                @Suppress("DEPRECATION")
                inline class Report(val event: StatusReported)

                internal class Handler : AbstractSubscriber() {
                    @JvmName("on")
                    @Subscribe
                    fun on(report: Report) = Unit
                }
                """),
            "The function `$handlerClass.on(Report)` takes the value class" +
                    " `io.spine.given.devices.Report` in place of a signal."
        )

        @Test
        fun `passed to a type alias which uses it in another one`() = shouldBeRejected(
            kotlin("""
                @JvmInline
                value class Outcome(val event: StatusReported)

                private typealias Many<T> = List<T>

                private typealias Outcomes<T> = Many<List<T>>

                internal class Handler : AbstractEventReactor() {
                    @React
                    fun on(event: DeviceRegistered): Outcomes<Outcome> = emptyList()
                }
                """),
            "The function `$handlerClass.on(DeviceRegistered)` returns the value class" +
                    " `io.spine.given.devices.Outcome` in place of a signal."
        )
    }

    @Nested inner class
    `report default values` {

        @Test
        fun `of a parameter`() {
            kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun on(
                        event: StatusReported,
                        context: EventContext = EventContext.getDefaultInstance()
                    ) = Unit
                }
                """).shouldBeRejected(defaultValues("context"))
        }

        @Test
        fun `of several parameters, in the order of their declaration`() {
            kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun on(
                        event: StatusReported = StatusReported.getDefaultInstance(),
                        context: EventContext = EventContext.getDefaultInstance()
                    ) = Unit
                }
                """).shouldBeRejected(defaultValues("event", "context"))
        }

        @Test
        fun `after type parameters`() {
            kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @Subscribe
                    fun <E : EventMessage> on(
                        event: StatusReported,
                        context: EventContext = EventContext.getDefaultInstance()
                    ) = Unit
                }
                """).shouldBeRejected(typeParameters("E"), defaultValues("context"))
        }

        /**
         * Asserts that the processor rejects the class for the default values that
         * the given function declares, while the runtime, which does not check
         * the function, accepts the class.
         *
         * @param function The reference to the function, without the package.
         * @param names The names of the parameters with default values.
         */
        private fun SourceFile.shouldBeRejectedAtCompileTime(
            function: String,
            vararg names: String
        ) {
            val result = compile(this)

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce
                    "The function `io.spine.given.devices.$function` gives its signature" +
                    " to the receptors that override it, which the runtime calls with" +
                    " all the arguments." + defaultValues(*names).removePrefix(" - Error:")
            shouldNotThrowAny { buildModel() }
        }

        @Test
        fun `of a receptor of an abstract class, which the runtime does not check`() {
            kotlin("""
                abstract class Base : AbstractSubscriber() {
                    @Subscribe
                    open fun on(
                        event: StatusReported,
                        context: EventContext = EventContext.getDefaultInstance()
                    ) = Unit
                }

                internal class Handler : Base() {
                    @Subscribe
                    override fun on(event: StatusReported, context: EventContext) = Unit
                }
                """).shouldBeRejectedAtCompileTime(
                    "Base.on(StatusReported, EventContext)", "context"
                )
        }

        @Test
        fun `of a contract method, which the runtime does not check`() {
            kotlin("""
                abstract class Base : AbstractSubscriber() {
                    @ContractFor(handler = Subscribe::class)
                    protected abstract fun accept(
                        event: StatusReported,
                        context: EventContext = EventContext.getDefaultInstance()
                    )
                }

                internal class Handler : Base() {
                    @Subscribe
                    override fun accept(event: StatusReported, context: EventContext) = Unit
                }
                """).shouldBeRejectedAtCompileTime(
                    "Base.accept(StatusReported, EventContext)", "context"
                )
        }

        @Test
        fun `of a contract method that no receptor overrides yet`() {
            val result = compile(kotlin("""
                abstract class Handler : AbstractSubscriber() {
                    @ContractFor(handler = Subscribe::class)
                    protected open fun accept(
                        event: StatusReported,
                        context: EventContext = EventContext.getDefaultInstance()
                    ) = Unit
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce
                    "`$handlerClass.accept(StatusReported, EventContext)` gives its signature"
        }

        @Test
        fun `unless suppressed, as other problems with the signature`() {
            compile(kotlin("""
                abstract class Base : AbstractSubscriber() {
                    @Suppress("ReceptorSignature")
                    @ContractFor(handler = Subscribe::class)
                    protected abstract fun accept(
                        event: StatusReported,
                        context: EventContext = EventContext.getDefaultInstance()
                    )
                }

                internal class Handler : Base() {
                    @Subscribe
                    override fun accept(event: StatusReported, context: EventContext) = Unit
                }
                """)).shouldCompile()
        }

        @Test
        fun `not of an override, which inherits them`() {
            kotlin("""
                abstract class Base : AbstractSubscriber() {
                    open fun on(
                        event: StatusReported,
                        context: EventContext = EventContext.getDefaultInstance()
                    ) = Unit
                }

                internal class Handler : Base() {
                    @Subscribe
                    override fun on(event: StatusReported, context: EventContext) = Unit
                }
                """).shouldBeAccepted()
        }

        @Test
        fun `not of an abstract function that is neither a receptor nor a contract`() {
            kotlin("""
                abstract class Base : AbstractSubscriber() {
                    abstract fun on(
                        event: StatusReported,
                        context: EventContext = EventContext.getDefaultInstance()
                    )
                }

                internal class Handler : Base() {
                    @Subscribe
                    override fun on(event: StatusReported, context: EventContext) = Unit
                }
                """).shouldBeAccepted()
        }

        @Test
        fun `once for a function with generated overloads`() {
            val source = kotlin("""
                internal class Handler : AbstractSubscriber() {
                    @JvmOverloads
                    @Subscribe
                    fun on(
                        event: StatusReported,
                        context: EventContext = EventContext.getDefaultInstance()
                    ) = Unit
                }
                """)
            val result = compile(source)

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce defaultValues("context")
            // The runtime reports the overload that it checks first.
            shouldThrow<SignatureMismatchException> { source.buildModel() }
                .message shouldContain defaultValues("context")
        }
    }

    @Nested inner class
    `allow suppressing` {

        /**
         * Asserts that the processor accepts the class, while the runtime still rejects it.
         */
        private fun SourceFile.shouldBeSuppressed() {
            compile(this).shouldCompile()
            shouldThrowAny { buildModel() }
        }

        @Test
        fun `a wrong signature, at the function`() = kotlin("""
            internal class Handler : AbstractSubscriber() {
                @Suppress("ReceptorSignature")
                @Subscribe
                fun on(command: ReportStatus) = Unit
            }
            """).shouldBeSuppressed()

        @Test
        fun `a wrong signature, at the class`() = java("""
            @SuppressWarnings("ReceptorSignature")
            class Handler extends AbstractSubscriber {
                @Subscribe
                String on(StatusReported event) {
                    return "";
                }
            }
            """).shouldBeSuppressed()

        @Test
        fun `a broken contract`() = kotlin("""
            abstract class Base : AbstractSubscriber() {
                protected open fun accept(event: EventMessage) = Unit
            }

            @Suppress("ReceptorSignature")
            class Handler : Base() {
                @Subscribe
                protected fun accept(event: StatusReported) = Unit
            }
            """).shouldBeSuppressed()

        @Test
        fun `a value class`() {
            compile(kotlin("""
                @JvmInline
                value class Report(val event: StatusReported)

                internal class Handler : AbstractSubscriber() {
                    @Suppress("ReceptorSignature")
                    @JvmName("on")
                    @Subscribe
                    fun on(report: Report) = Unit
                }
                """)).shouldCompile()
        }

        @Test
        fun `a deprecated result, at the function`() {
            compile(kotlin("""
                internal class Handler : AbstractEventReactor() {
                    @Suppress("DEPRECATION", "DeprecatedReceptorResult")
                    @React
                    fun on(event: StatusReported): io.spine.server.model.Nothing =
                        io.spine.server.model.Nothing.getDefaultInstance()
                }
                """)).shouldCompile()
        }

        @Test
        fun `with the constants of the IDs in Kotlin`() = kotlin("""
            internal class Handler : AbstractEventReactor() {
                @Suppress(
                    "DEPRECATION",
                    io.spine.server.model.DeprecatedResultError.SUPPRESSION_ID,
                    io.spine.server.model.ReceptorRules.SUPPRESSION_ID
                )
                @React
                fun <T> on(event: StatusReported): io.spine.server.model.Nothing =
                    io.spine.server.model.Nothing.getDefaultInstance()

                @Suppress(io.spine.server.model.ReceptorRules.SUPPRESSION_ID)
                @React
                fun on(command: ReportStatus): NoReaction = NoReaction.getDefaultInstance()
            }
            """).shouldBeSuppressed()

        @Test
        fun `with the constants of the IDs in Java`() = java("""
            class Handler extends AbstractEventReactor {
                @SuppressWarnings({
                    "deprecation",
                    io.spine.server.model.DeprecatedResultError.SUPPRESSION_ID
                })
                @React
                io.spine.server.model.Nothing on(StatusReported event) {
                    return io.spine.server.model.Nothing.getDefaultInstance();
                }

                @SuppressWarnings(io.spine.server.model.ReceptorRules.SUPPRESSION_ID)
                @React
                NoReaction on(ReportStatus command) {
                    return NoReaction.getDefaultInstance();
                }
            }
            """).shouldBeSuppressed()

        @Test
        fun `but not a deprecated result, at the class`() {
            val result = compile(kotlin("""
                @Suppress("DEPRECATION", "DeprecatedReceptorResult", "ReceptorSignature")
                internal class Handler : AbstractEventReactor() {
                    @React
                    fun on(event: StatusReported): io.spine.server.model.Nothing =
                        io.spine.server.model.Nothing.getDefaultInstance()
                }
                """))

            result.exitCode shouldBe COMPILATION_ERROR
            result.messages shouldContainOnlyOnce
                    "returns the deprecated `io.spine.server.model.Nothing`"
        }
    }

    @Test
    fun `report a parameter given by a type variable bound by an interface only`() {
        // The type variable is erased to its bound, the interface of all events,
        // which is not a type of an event a subscriber can take.
        kotlin("""
            internal class Handler<E : EventMessage> : AbstractSubscriber() {
                @Subscribe
                fun on(event: E, context: EventContext) = Unit
            }
            """).shouldBeRejected(wrongParameters("Subscribe"))
    }

    @Test
    fun `report a wrong signature even if misplaced receptors are suppressed`() {
        kotlin("""
            @Suppress("MisplacedReceptorAnnotation")
            internal class Handler : AbstractSubscriber() {
                @Subscribe
                fun on(command: ReportStatus) = Unit
            }
            """).shouldBeRejected(wrongParameters("Subscribe"))
    }

    @Test
    fun `not check the signatures in an abstract class`() {
        kotlin("""
            abstract class Base<E : EventMessage> : AbstractEventReactor() {
                @React
                abstract fun on(event: E): Any
            }

            internal class Handler : Base<StatusReported>() {
                @React
                override fun on(event: StatusReported): NoReaction =
                    NoReaction.getDefaultInstance()
            }
            """).shouldBeAccepted()
    }

    @Test
    fun `report only the deprecated result of a receptor with a wrong signature`() {
        val result = compile(kotlin("""
            class Handler : AbstractEventReactor() {
                @Suppress("DEPRECATION")
                @React
                fun on(command: ReportStatus): io.spine.server.model.Nothing =
                    io.spine.server.model.Nothing.getDefaultInstance()
            }
            """))

        result.exitCode shouldBe COMPILATION_ERROR
        result.messages shouldContain "returns the deprecated `io.spine.server.model.Nothing`"
        result.messages shouldNotContain "is declared with"
    }

    @Test
    fun `report only the placement of a misplaced receptor with a wrong signature`() {
        val result = compile(kotlin("""
            class Handler : AbstractEventReactor() {
                @Subscribe
                fun on(command: ReportStatus): Int = 0
            }
            """))

        result.exitCode shouldBe COMPILATION_ERROR
        result.messages shouldContain "event reactors do not subscribe to events"
        result.messages shouldNotContain "is declared with"
    }

    @Test
    fun `report the instance method of a static function of a companion object`() {
        val result = compile(kotlin("""
            class Handler {
                companion object : AbstractSubscriber() {
                    @JvmStatic
                    @Subscribe
                    internal fun on(command: ReportStatus) = Unit
                }
            }
            """))

        result.exitCode shouldBe COMPILATION_ERROR
        result.messages shouldContainOnlyOnce "`$handlerClass\$Companion.on(ReportStatus)`"
        result.messages shouldContainOnlyOnce wrongParameters("Subscribe")
    }

    @Test
    fun `see a context parameter as the first parameter of the method`() {
        val result = newCompilation(ReceptorPlacementProcessorProvider())
            .apply {
                kotlincArguments += "-Xcontext-parameters"
                sources = listOf(kotlin("""
                    internal class Handler : AbstractSubscriber() {
                        context(event: StatusReported)
                        @Subscribe
                        fun on(context: EventContext) = Unit

                        context(context: EventContext)
                        @Subscribe
                        fun on(event: DeviceRegistered) = Unit
                    }
                    """))
            }.compileSilently()

        result.exitCode shouldBe COMPILATION_ERROR
        result.messages shouldContain "`$handlerClass.on(EventContext, DeviceRegistered)`"
        result.messages shouldContainOnlyOnce wrongParameters("Subscribe")
    }

    @Test
    fun `check a receptor taking a type generated in a later round`() {
        val generator = SourceGeneratingProvider("Report", """
            package io.spine.given.devices

            typealias Report = io.spine.given.devices.commands.ReportStatus
            """.trimIndent())
        val result = newCompilation(generator, ReceptorPlacementProcessorProvider())
            .apply {
                sources = listOf(kotlin("""
                    internal class Handler : AbstractSubscriber() {
                        @Subscribe
                        fun on(report: Report) = Unit
                    }
                    """))
            }.compileSilently()

        result.exitCode shouldBe COMPILATION_ERROR
        result.messages shouldContainOnlyOnce wrongParameters("Subscribe")
    }

    @Test
    fun `check a receptor whose contract takes a type generated in a later round`() {
        val generator = SourceGeneratingProvider("Signal", """
            package io.spine.given.devices

            typealias Signal = io.spine.base.EventMessage
            """.trimIndent())
        val result = newCompilation(generator, ReceptorPlacementProcessorProvider())
            .apply {
                sources = listOf(kotlin("""
                    abstract class Base : AbstractSubscriber() {
                        protected open fun accept(event: Signal) = Unit
                    }

                    class Handler : Base() {
                        @Subscribe
                        protected fun accept(event: StatusReported) = Unit
                    }
                    """))
            }.compileSilently()

        result.exitCode shouldBe COMPILATION_ERROR
        result.messages shouldContainOnlyOnce "which is not marked with `@ContractFor`."
    }
}
