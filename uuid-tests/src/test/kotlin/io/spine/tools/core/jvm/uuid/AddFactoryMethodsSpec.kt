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

import io.kotest.matchers.string.shouldContain
import io.spine.tools.core.jvm.GeneratedAnnotation
import io.spine.tools.core.jvm.settings.noParameter
import io.spine.tools.psi.java.method
import java.nio.file.Path
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

@DisplayName("`AddFactoryMethods` should")
internal class AddFactoryMethodsSpec {

    private val annotationText = GeneratedAnnotation.forPsi().text

    companion object : UuidPluginTestSetup(
        AddFactoryMethods::class.java,
        noParameter
    ) {

        @BeforeAll
        @JvmStatic
        fun setup(@TempDir projectDir: Path) {
            generateCode(projectDir)
        }
    }

    @Test
    fun `add factory method 'generate()'`() {
        generatedCode shouldContain "public static $uuidType generate() {"
        cls.method("generate").text shouldContain annotationText
    }

    @Test
    fun `add factory method 'of()'`() {
        generatedCode shouldContain "public static $uuidType of(String uuid) {"
        cls.method("of").text shouldContain annotationText
    }
}
