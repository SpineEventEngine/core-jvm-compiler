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

import com.intellij.psi.PsiClass
import com.intellij.psi.PsiJavaFile
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.spine.annotation.Generated
import io.spine.tools.core.jvm.entity.EntityPlugin.Companion.QUERY_CLASS_NAME
import io.spine.tools.core.jvm.entity.EntityPluginTestSetup
import io.spine.tools.kotlin.reference
import io.spine.tools.psi.java.topLevelClass
import java.nio.file.Path
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

@DisplayName("`QueryClass` should")
internal class QueryClassSpec {

    companion object : EntityPluginTestSetup() {

        private lateinit var entityStateClass: PsiClass

        @BeforeAll
        @JvmStatic
        fun setup(@TempDir projectDir: Path) {
            runPipeline(projectDir)
            val sourceFile = file(departmentJava)
            val psiFile = sourceFile.psi() as PsiJavaFile
            entityStateClass = psiFile.topLevelClass
        }

        fun queryClass(): PsiClass? = entityStateClass.findInnerClassByName(QUERY_CLASS_NAME, false)
    }

    @Test
    fun `be nested under the entity state`() {
        queryClass() shouldNotBe null
    }

    @Test
    fun `be annotated as 'Generated'`() {
        queryClass()!!.run {
            annotations.size shouldBe 1
            annotations[0].qualifiedName shouldBe Generated::class.reference
        }
    }
}
