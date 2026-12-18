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

@DisplayName("`OuterClassAnnotator` should")
internal class OuterClassAnnotatorSpec {

    companion object : AnnotationPluginTestSetup() {

        @BeforeAll
        @JvmStatic
        fun setup(@TempDir projectDir: Path) {
            generateCode(projectDir)
        }
    }

    @Test
    fun `annotate the outer class of a single-file proto with a file-wide option`() {
        val code = code("OuterInternal")
        code shouldContain INTERNAL
        // The annotation must precede the outer class declaration.
        val outerClass = code.substringBefore("class OuterInternal")
        outerClass shouldContain INTERNAL
    }

    @Test
    fun `not annotate the outer class when the file-wide option is 'false'`() {
        code("OuterReverting") shouldNotContain INTERNAL
    }
}
