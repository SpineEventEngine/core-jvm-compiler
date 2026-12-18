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

package io.spine.tools.core.jvm.annotation

import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import java.nio.file.Path
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

@DisplayName("`MethodPatternAnnotator` should")
internal class MethodPatternAnnotatorSpec {

    companion object : AnnotationPluginTestSetup(
        internalMethodNames = listOf("getValue")
    ) {

        @BeforeAll
        @JvmStatic
        fun setup(@TempDir projectDir: Path) {
            generateCode(projectDir)
        }
    }

    @Test
    fun `annotate methods matching a pattern as 'internal'`() {
        val code = code("PlainOne")
        code.substringBefore("getValue") shouldContain INTERNAL
    }

    @Test
    fun `not annotate methods which do not match`() {
        // The message has the `value` field, so only `getValue` must be annotated,
        // and `getValueBytes` must stay intact.
        val code = code("PlainOne")
        val betweenAccessors = code
            .substringAfter("getValue")
            .substringBefore("getValueBytes")
        betweenAccessors shouldNotContain INTERNAL
    }

    @Test
    fun `not duplicate annotations added by other annotators`() {
        // Accessors of the `value` field of `Carrier` are annotated by `FieldAnnotator`
        // first. The method pattern matches `getValue`, and the annotator must skip it.
        val code = code("Carrier")
        code shouldNotContain Regex("${Regex.escape(INTERNAL)}\\s+${Regex.escape(INTERNAL)}")
    }
}
