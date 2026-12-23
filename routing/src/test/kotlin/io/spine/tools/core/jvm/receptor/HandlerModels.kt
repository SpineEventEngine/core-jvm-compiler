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
import com.tschuchort.compiletesting.KotlinCompilation.ExitCode.OK
import com.tschuchort.compiletesting.SourceFile
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import io.spine.logging.testing.tapConsole
import io.spine.server.command.AbstractAssignee
import io.spine.server.command.AbstractCommander
import io.spine.server.command.model.AssigneeClass.asCommandAssigneeClass
import io.spine.server.command.model.CommanderClass.asCommanderClass
import io.spine.server.event.AbstractEventReactor
import io.spine.server.event.AbstractSubscriber
import io.spine.server.event.model.EventReactorClass.asReactorClass
import io.spine.server.event.model.EventSubscriberClass.asEventSubscriberClass
import io.spine.tools.core.jvm.routing.processor.compileSilently
import io.spine.tools.core.jvm.routing.processor.newCompilation
import java.io.File
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi

/**
 * Builds the runtime model of the given handler class of this source file,
 * compiled without the processor.
 *
 * The class must derive from [AbstractAssignee], [AbstractCommander],
 * [AbstractEventReactor], or [AbstractSubscriber].
 *
 * The runtime logs a warning for a receptor declared with an issue it tolerates,
 * such as an access modifier it does not recommend. The console output of building
 * the model is discarded, so that such expected warnings do not clutter the test output.
 *
 * @param handlerClass The binary name of the handler class.
 * @param libraries The classpath elements that the source file needs besides the default ones.
 * @see tapConsole
 */
@OptIn(ExperimentalCompilerApi::class) // For `KotlinCompilation` and its results.
internal fun SourceFile.buildModel(handlerClass: String, vararg libraries: File) {
    val result = newCompilation()
        .apply {
            classpaths = classpaths + libraries
            sources = listOf(this@buildModel)
        }
        .compileSilently()
    result.shouldCompile()
    val cls = result.classLoader.loadClass(handlerClass)
    tapConsole {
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
}

/**
 * Compiles this source file without the processor, so that other code can use it
 * as a library.
 *
 * @return the directory with the compiled classes.
 */
@OptIn(ExperimentalCompilerApi::class) // For `KotlinCompilation` and its results.
internal fun SourceFile.compileLibrary(): File {
    val result = newCompilation()
        .apply { sources = listOf(this@compileLibrary) }
        .compileSilently()
    result.shouldCompile()
    return result.outputDirectory
}

/**
 * Asserts that the compilation succeeded, showing its messages otherwise.
 */
@OptIn(ExperimentalCompilerApi::class) // For `KotlinCompilation` and its results.
internal fun JvmCompilationResult.shouldCompile() {
    withClue(messages) {
        exitCode shouldBe OK
    }
}
