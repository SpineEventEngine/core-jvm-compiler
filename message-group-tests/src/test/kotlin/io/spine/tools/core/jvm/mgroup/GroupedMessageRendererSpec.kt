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

package io.spine.tools.core.jvm.mgroup

import io.kotest.matchers.string.shouldContain
import io.spine.tools.core.jvm.PluginTestSetup
import io.spine.tools.core.jvm.mgroup.given.CustomField
import io.spine.tools.core.jvm.mgroup.given.StudentIdClass
import io.spine.tools.core.jvm.settings.GroupSettings
import java.nio.file.Path
import kotlin.io.path.Path
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

@DisplayName("`GroupedMessageRenderer` should")
internal class GroupedMessageRendererSpec {

    companion object : PluginTestSetup<GroupSettings>(
        MessageGroupPlugin(),
        MessageGroupPlugin.SETTINGS_ID
    ) {
        lateinit var code: String

        @BeforeAll
        @JvmStatic
        fun setup(@TempDir projectDir: Path) {
            val settings = createSettings(projectDir)
            val setup = setup(projectDir, settings)
            val pipeline = setup.createPipeline()
            pipeline()
            val sourceFileSet = pipeline.sources[0]
            code = sourceFileSet.find(
                Path("io/spine/tools/core/mgroup/given/Student.java")
            )!!.code()
        }

        override fun createSettings(projectDir: Path): GroupSettings {
            val codegenConfig = createCompilerSettings(projectDir)
            codegenConfig.forMessage("given.groups.Student") {
                it.markFieldsAs(CustomField::class.java.canonicalName)
                it.useAction(StudentIdClass::class.java.canonicalName)
            }
            return codegenConfig.toProto().groupSettings
        }
    }

    @Test
    fun `render 'Field' class`() {
        code shouldContain "public static final class Field"
    }

    @Test
    fun `render a nested class using a renderer`() {
        code shouldContain "public static final class ${StudentIdClass.CLASS_NAME}"
    }
}
