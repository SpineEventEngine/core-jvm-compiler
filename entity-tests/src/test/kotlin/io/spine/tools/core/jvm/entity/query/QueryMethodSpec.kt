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

package io.spine.tools.core.jvm.entity.query

import com.intellij.psi.PsiJavaFile
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.spine.tools.core.jvm.entity.EntityPlugin.Companion.QUERY_BUILDER_CLASS_NAME
import io.spine.tools.core.jvm.entity.EntityPlugin.Companion.QUERY_METHOD_NAME
import io.spine.tools.core.jvm.entity.EntityPluginTestSetup
import io.spine.tools.psi.java.method
import io.spine.tools.psi.java.topLevelClass
import java.nio.file.Path
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.io.TempDir

@DisplayName("`QueryMethod` should")
internal class QueryMethodSpec {

    companion object : EntityPluginTestSetup() {

        lateinit var psiFile: PsiJavaFile

        @BeforeAll
        @JvmStatic
        fun setup(@TempDir projectDir: Path) {
            runPipeline(projectDir)
            val sourceFile = file(departmentJava)
            psiFile = sourceFile.psi() as PsiJavaFile
        }
    }

    @Test
    fun `generated the 'query()' method`() {
        val method = assertDoesNotThrow {
            psiFile.topLevelClass.method(QUERY_METHOD_NAME)
        }
        method.returnType shouldNotBe null
        method.returnType!!.presentableText shouldBe QUERY_BUILDER_CLASS_NAME
    }
}
