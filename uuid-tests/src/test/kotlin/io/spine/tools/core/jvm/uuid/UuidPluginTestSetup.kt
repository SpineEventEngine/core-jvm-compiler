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

package io.spine.tools.core.jvm.uuid

import com.google.protobuf.Message
import com.intellij.psi.PsiClass
import com.intellij.psi.PsiJavaFile
import io.spine.protobuf.pack
import io.spine.tools.compiler.jvm.render.MessageAction
import io.spine.tools.compiler.render.actions
import io.spine.tools.core.jvm.PluginTestSetup
import io.spine.tools.core.jvm.settings.Uuids
import io.spine.tools.core.jvm.settings.copy
import io.spine.tools.psi.java.topLevelClass
import java.nio.file.Path
import kotlin.io.path.Path
import org.junit.jupiter.api.io.TempDir

/**
 * The base class for companion objects of test suites that test codegen
 * actions of [UuidPlugin].
 */
abstract class UuidPluginTestSetup(
    private val actionClass: Class<out MessageAction<*>>,
    private val parameter: Message,
) : PluginTestSetup<Uuids>(UuidPlugin(), UuidPlugin.SETTINGS_ID) {

    val uuidType = "AccountId"

    lateinit var generatedCode: String
    lateinit var cls: PsiClass

    /**
     * Creates an instance of [Uuids] with only one action under the test.
     */
    override fun createSettings(projectDir: Path): Uuids {
        val codegenConfig = createCompilerSettings(projectDir)
        return codegenConfig.toProto().uuids.copy {
            actions = actions {
                action.put(actionClass.name, parameter.pack())
            }
        }
    }

    fun generateCode(@TempDir projectDir: Path) {
        runPipeline(projectDir)
        val sourceFile = file(Path("io/spine/tools/core/jvm/uuid/given/$uuidType.java"))
        generatedCode = sourceFile.code()
        val file = sourceFile.psi() as PsiJavaFile
        cls = file.topLevelClass
    }
}
