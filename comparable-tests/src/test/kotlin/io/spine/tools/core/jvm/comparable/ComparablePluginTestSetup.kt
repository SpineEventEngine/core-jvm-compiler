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

import com.google.protobuf.Any
import com.intellij.psi.PsiClass
import com.intellij.psi.PsiJavaFile
import io.spine.tools.compiler.jvm.render.MessageAction
import io.spine.tools.compiler.render.actions
import io.spine.tools.core.jvm.PluginTestSetup
import io.spine.tools.core.jvm.settings.Comparables
import io.spine.tools.core.jvm.settings.comparables
import io.spine.tools.psi.java.topLevelClass
import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.reflect.KClass

/**
 * The base class for companion objects of test suites that test codegen
 * actions of [ComparablePlugin].
 */
open class ComparablePluginTestSetup(
    private val actionClass: KClass<out MessageAction<*>>
) : PluginTestSetup<Comparables>(ComparablePlugin(), ComparablePlugin.SETTINGS_ID) {

    /**
     * Creates an instance of [Comparables] with a single action under the test.
     */
    override fun createSettings(projectDir: Path): Comparables = comparables {
        actions = actions {
            action.put(actionClass.java.name, Any.getDefaultInstance())
        }
    }

    /**
     * Returns the generated code for the given [message] name in a form of [PsiClass].
     *
     * The message name should be in a simple form like "Account" or "AccountId".
     */
    fun generatedCodeOf(message: String): PsiClass {
        val sourcePath = Path("io/spine/tools/core/jvm/comparable/given/$message.java")
        val sourceFile = file(sourcePath)
        val psiFile = sourceFile.psi() as PsiJavaFile
        return psiFile.topLevelClass
    }
}
