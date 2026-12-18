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

package io.spine.tools.core.jvm.comparable

import com.google.protobuf.Message
import com.intellij.psi.PsiClass
import com.intellij.psi.PsiField
import io.kotest.matchers.nulls.shouldBeNull
import io.spine.protobuf.defaultInstance
import io.spine.testing.compiler.acceptingOnly
import io.spine.testing.compiler.assertCompilationError
import io.spine.testing.logging.mute.withLoggingMutedIn
import io.spine.tools.compiler.Compilation
import io.spine.tools.core.jvm.comparable.AddComparatorSpec.Companion.generatedCodeOf
import io.spine.tools.core.jvm.comparable.action.AddComparator
import java.nio.file.Path

/**
 * Runs the [block] with logging muted in the `io.spine.tools.core.jvm.comparable` package.
 */
internal fun muteLogging(block: () -> Unit) {
    withLoggingMutedIn(listOf(AddComparator::class.java.packageName), block)
}

/**
 * Asserts that the given message doesn't have a comparator.
 */
internal inline fun <reified T : Message> assertNoComparator() {
    val psiClass = generatedCodeOf(T::class.simpleName!!)
    val field = psiClass.findComparatorField()
    field.shouldBeNull()
}

internal fun PsiClass.findComparatorField(): PsiField? =
    fields.firstOrNull { it.name == "comparator" }

/**
 * Compiles only the given message expecting the [Compilation.Error] to be thrown.
 *
 * If the error is not thrown, the test calling this fixture fails.
 *
 * @param M The type of the message to compile.
 * @param projectDir The working directory for the test project.
 * @return compilation error thrown during the compilation.
 */
inline fun <reified M: Message> assertCompilationFails(projectDir: Path): Compilation.Error {
    val message = M::class.java.defaultInstance.descriptorForType
    val setup = ComparablePluginTestSetup(AddComparator::class)
    val (error, _) = assertCompilationError {
        setup.runPipeline(projectDir, acceptingOnly(message))
    }
    return error
}
