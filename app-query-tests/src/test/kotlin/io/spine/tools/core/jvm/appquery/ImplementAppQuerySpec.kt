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

package io.spine.tools.core.jvm.appquery

import com.intellij.psi.PsiClass
import com.intellij.psi.PsiJavaFile
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotContain
import io.spine.base.AppQueryMessage
import io.spine.tools.core.jvm.appquery.given.ReadBoardStats
import io.spine.tools.psi.java.topLevelClass
import java.nio.file.Path
import kotlin.io.path.Path
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

/**
 * Tests the code which [AppQueryPlugin] generates for the fixtures in
 * `given/appquery/board_queries.proto` and `given/appquery/board.proto`.
 */
@DisplayName("`AppQueryPlugin` should")
internal class ImplementAppQuerySpec {

    companion object : AppQueryPluginTestSetup() {

        @BeforeAll
        @JvmStatic
        fun setup(@TempDir projectDir: Path) {
            runPipeline(projectDir)
        }

        /**
         * Locates the class of a message generated for the fixtures.
         *
         * @param topLevel The simple name of the top-level class, which also names
         *   the Java file.
         * @param nested The simple names of the nested classes, from the outermost one.
         */
        fun classOf(topLevel: String, vararg nested: String): PsiClass {
            val path = Path("io/spine/tools/core/jvm/appquery/given/$topLevel.java")
            val psiFile = file(path).psi() as PsiJavaFile
            return nested.fold(psiFile.topLevelClass) { cls, name ->
                checkNotNull(cls.findInnerClassByName(name, false)) {
                    "The class `${cls.qualifiedName}` does not have an inner class `$name`."
                }
            }
        }
    }

    @Test
    fun `make 'Query' implement 'AppQueryMessage' parameterized with its 'Response'`() {
        val query = classOf("ReadBoardStats", "Query")
        query.interfaces() shouldContain
                "$APP_QUERY_MESSAGE<${ReadBoardStats.Response::class.java.canonicalName}>"
    }

    @Test
    fun `leave 'Response' as it is`() {
        val response = classOf("ReadBoardStats", "Response")
        response.interfaces() shouldNotContain APP_QUERY_MESSAGE
    }

    @Test
    fun `leave the message declaring an Application Query as it is`() {
        val declaring = classOf("ReadBoardStats")
        declaring.interfaces() shouldNotContain APP_QUERY_MESSAGE
    }

    @Test
    fun `leave a message without 'Query' and 'Response' as it is`() {
        val summary = classOf("BoardSummary")
        summary.interfaces() shouldNotContain APP_QUERY_MESSAGE
    }

    @Test
    fun `ignore a nested message which nests 'Query' and 'Response'`() {
        val query = classOf("BoardArchive", "Lookup", "Query")
        query.interfaces() shouldNotContain APP_QUERY_MESSAGE
    }

    @Test
    fun `ignore the files which do not match the file patterns`() {
        val query = classOf("BoardProto", "Dashboard", "Query")
        query.interfaces() shouldNotContain APP_QUERY_MESSAGE
    }
}

/**
 * The canonical name of [AppQueryMessage] as it is referenced in the generated code.
 */
private val APP_QUERY_MESSAGE: String = AppQueryMessage::class.java.canonicalName

/**
 * Obtains the interfaces which this class implements, as they are referenced in the code,
 * with generic arguments and without the whitespace.
 *
 * Each interface is listed both as referenced and by its raw name, without the generic
 * arguments; for an interface without generic arguments, the two are the same and are
 * listed once. So, `shouldNotContain` with a raw name also rules out the parameterized
 * references to the interface.
 */
private fun PsiClass.interfaces(): List<String> =
    implementsList?.referenceElements
        ?.map { it.text.filterNot(Char::isWhitespace) }
        ?.flatMap { listOf(it, it.substringBefore('<')) }
        ?.distinct()
        ?: emptyList()
