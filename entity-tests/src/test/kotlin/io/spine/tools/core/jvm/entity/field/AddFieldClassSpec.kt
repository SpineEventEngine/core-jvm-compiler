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

package io.spine.tools.core.jvm.entity.field

import com.intellij.psi.PsiJavaFile
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.spine.annotation.Generated
import io.spine.string.Indent.Companion.defaultJavaIndent
import io.spine.tools.core.jvm.entity.EntityPluginTestSetup
import io.spine.tools.core.jvm.entity.assertHasMethod
import io.spine.tools.core.jvm.entity.innerClass
import io.spine.tools.core.jvm.field.AddFieldClass.Companion.NAME
import io.spine.tools.java.reference
import io.spine.tools.psi.java.locate
import java.nio.file.Path
import kotlin.io.path.Path
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

@DisplayName("`AddFieldClass` should")
internal class AddFieldClassSpec {

    companion object : EntityPluginTestSetup() {

        private const val ENTITY_STATE = "Department"

        lateinit var entityStateCode: String
        private lateinit var psiFile: PsiJavaFile

        @BeforeAll
        @JvmStatic
        fun setup(@TempDir projectDir: Path) {
            runPipeline(projectDir)
            val sourceFile = file(departmentJava)
            entityStateCode = sourceFile.code()
            psiFile = sourceFile.psi() as PsiJavaFile
        }

        fun fieldClass() = psiFile.locate(ENTITY_STATE, NAME)
    }

    @Test
    fun `be 'public', 'static', and 'final'`() {
        val decl = defaultJavaIndent.toString() + "public static final class $NAME"
        entityStateCode shouldContain decl
    }

    @Test
    fun `nested under the entity state class`() {
        fieldClass() shouldNotBe null
    }

    @Test
    fun `provide methods for accessing fields`() {
        val fieldClass = fieldClass()!!
        fieldClass.run {
            assertHasMethod("key")
            assertHasMethod("name")
            assertHasMethod("description")
            assertHasMethod("manager")
            assertHasMethod("staff")
        }
    }

    @Test
    fun `provide nested classes for fields with message types`() {
        val fieldClass = fieldClass()!!
        fieldClass.innerClass("DepartmentKeyField").run {
            assertHasMethod("uuid")
        }
        fieldClass.innerClass("EmployeeField").run {
            assertHasMethod("id")
            assertHasMethod("name")
        }
    }

    @Test
    fun `be annotated as 'Generated'`() {
        fieldClass()!!.run {
            annotations.size shouldBe 1
            annotations[0].qualifiedName shouldBe Generated::class.java.reference
        }
    }
}
