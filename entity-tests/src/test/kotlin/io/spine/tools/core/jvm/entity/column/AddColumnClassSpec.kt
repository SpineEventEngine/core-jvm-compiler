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

package io.spine.tools.core.jvm.entity.column

import com.intellij.psi.PsiJavaFile
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.spine.annotation.Generated
import io.spine.string.Indent.Companion.defaultJavaIndent
import io.spine.tools.core.jvm.entity.EntityPlugin.Companion.COLUMN_CLASS_NAME
import io.spine.tools.core.jvm.entity.EntityPlugin.Companion.DEFINITIONS_METHOD_NAME
import io.spine.tools.core.jvm.entity.EntityPluginTestSetup
import io.spine.tools.core.jvm.entity.assertDoesNotHaveMethod
import io.spine.tools.core.jvm.entity.assertHasMethod
import io.spine.tools.java.reference
import io.spine.tools.psi.java.locate
import java.nio.file.Path
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

@DisplayName("`AddColumnClass` should")
internal class AddColumnClassSpec {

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

        fun columnClass() = psiFile.locate(ENTITY_STATE, COLUMN_CLASS_NAME)
    }

    @Test
    fun `be 'public', 'static', and 'final'`() {
        val decl = defaultJavaIndent.toString() + "public static final class $COLUMN_CLASS_NAME"
        entityStateCode shouldContain decl
    }

    @Test
    fun `be nested under the entity state class`() {
        columnClass() shouldNotBe null
    }

    @Test
    fun `provide 'definitions' method`() {
        val methods = columnClass()!!.findMethodsByName(DEFINITIONS_METHOD_NAME)
        methods.size shouldBe 1
    }

    /**
     * Tests that the `Column` class has methods only for the marked fields.
     *
     * See also a similar test for generated `QueryBuilder` class.
     *
     * @see io.spine.tools.core.jvm.entity.query.QueryBuilderClassSpec
     */
    @Test
    fun `expose methods for columns`() {
        val columnClass = columnClass()!!
        columnClass.run {
            // See that we have methods for columns.
            assertHasMethod("name")
            assertHasMethod("description")
            assertHasMethod("manager")

            // See that we don't have methods for other fields.
            assertDoesNotHaveMethod("key")
            assertDoesNotHaveMethod("staff")
        }
    }

    @Test
    fun `be annotated as 'Generated'`() {
        columnClass()!!.run {
            annotations.size shouldBe 1
            annotations[0].qualifiedName shouldBe Generated::class.java.reference
        }
    }
}
