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

package io.spine.core.jvm.marker

import io.kotest.matchers.string.shouldContain
import java.nio.file.Path
import kotlin.io.path.Path
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

@DisplayName("`IsOptionRenderer` should")
internal class IsOptionRendererSpec {

    companion object : MarkerPluginTestSetup() {

        @BeforeAll
        @JvmStatic
        fun setup(@TempDir projectDir: Path) {
            generateCode(projectDir)
        }
    }

    @Test
    fun `implement an interface via a simple name`() {
        val javaFiles = files(Path(animalDir), "Unicorn", "Dragon")

        javaFiles.forEach {
            val code = file(it).code()
            code shouldContain "Fictional {"
        }
    }

    @Test
    fun `implement an interface via a fully qualified name`() {
        val javaFiles = files(
            Path("io/spine/tools/core/jvm/marker/given/animal/fiction/greek"),
            "Pegasus", "Hippalektryon"
        )

        val qualifiedInterface = "$animalPackage.Fictional {"

        javaFiles.forEach {
            val code = file(it).code()
            code shouldContain qualifiedInterface
        }
    }
}
