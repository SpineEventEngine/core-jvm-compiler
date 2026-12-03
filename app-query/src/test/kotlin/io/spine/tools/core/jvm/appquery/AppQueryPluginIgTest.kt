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
import io.kotest.matchers.collections.shouldContain
import io.spine.base.AppQueryMessage
import io.spine.testing.SlowTest
import io.spine.tools.gradle.task.JavaTaskName.Companion.compileJava
import io.spine.tools.gradle.testing.GradleProject.Companion.setupAt
import io.spine.tools.psi.java.Environment
import io.spine.tools.psi.java.Parser
import io.spine.tools.psi.java.topLevelClass
import java.io.File
import org.gradle.testkit.runner.internal.DefaultGradleRunner
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

/**
 * Tests [AppQueryPlugin] in the Gradle build of a consumer project.
 *
 * Unlike the specs of the `app-query-tests` module, which run the Compiler in-process,
 * the build applies the CoreJvm Compiler Gradle plugin published to Maven Local,
 * runs the Compiler CLI with the classes the CLI bundles, and compiles the generated code.
 *
 * The test project is located in the `resources/app-query-plugin-test` directory.
 */
@SlowTest
@DisplayName("`AppQueryPlugin` in a Gradle build should")
internal class AppQueryPluginIgTest {

    companion object {

        private lateinit var queryClass: PsiClass

        @BeforeAll
        @JvmStatic
        fun compileProject(@TempDir projectDir: File) {
            val project = setupAt(projectDir)
                .copyBuildSrc()
                .withSharedTestKitDirectory()
                .fromResources("app-query-plugin-test")
                .create()
            (project.runner as DefaultGradleRunner).withJvmArguments(
                "-Xmx8g",
                "-XX:MaxMetaspaceSize=1512m",
                "-XX:+UseParallelGC",
                "-XX:+HeapDumpOnOutOfMemoryError"
            )
            project.executeTask(compileJava)
            val generated = projectDir.resolve(
                "sub-module/generated/main/java/io/acme/board/ReadBoardStats.java"
            )
            val javaFile = Parser(Environment.project).parse(generated.readText(), generated)
            queryClass = checkNotNull(
                javaFile.topLevelClass.findInnerClassByName("Query", false)
            ) {
                "The class `ReadBoardStats` does not have the nested class `Query`."
            }
        }
    }

    @Test
    fun `make 'Query' implement 'AppQueryMessage' parameterized with its 'Response'`() {
        val interfaces = queryClass.implementsList?.referenceElements
            ?.map { it.text.filterNot(Char::isWhitespace) }
            .orEmpty()
        // The real class, rather than the name the plugin uses, catches a typo in that name.
        val appQueryMessage = AppQueryMessage::class.java.canonicalName
        interfaces shouldContain "$appQueryMessage<io.acme.board.ReadBoardStats.Response>"
    }
}
