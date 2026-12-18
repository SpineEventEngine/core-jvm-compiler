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
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

@DisplayName("`FieldAnnotator` should")
internal class FieldAnnotatorSpec {

    companion object : AnnotationPluginTestSetup() {

        @BeforeAll
        @JvmStatic
        fun setup(@TempDir projectDir: Path) {
            generateCode(projectDir)
        }
    }

    @Nested inner class
    `annotate field accessors` {

        @Test
        fun `in a message class and its builder`() {
            val code = code("Carrier")
            code shouldContain INTERNAL
            // The annotation goes right above the accessors of the `value` field.
            code.substringBefore("getValue") shouldContain INTERNAL
        }

        @Test
        fun `in the 'MessageOrBuilder' interface`() {
            code("CarrierOrBuilder") shouldContain INTERNAL
        }

        @Test
        fun `of repeated fields`() {
            val code = code("Carrier")
            code.substringBefore("getTagsList") shouldContain BETA
        }

        @Test
        fun `of map fields`() {
            val code = code("Carrier")
            code.substringBefore("getAttrsMap") shouldContain EXPERIMENTAL
        }

        @Test
        fun `with several annotations for a field with several options`() {
            val code = code("Carrier")
            val beforeBoth = code.substringBefore("getBothBytes")
            beforeBoth shouldContain INTERNAL
            beforeBoth shouldContain BETA
        }

        @Test
        fun `of fields enclosed in an outer class`() {
            code("InternalFieldSingle") shouldContain INTERNAL
        }
    }

    @Test
    fun `not annotate accessors of fields without API level options`() {
        // The `PlainOne` message has the `value` field with no options.
        code("PlainOne") shouldNotContain INTERNAL
    }

    @Test
    fun `not annotate accessors of a field with the option set to 'false'`() {
        // The `off` field of the `Reverting` message has `(internal) = false`.
        code("Reverting") shouldNotContain INTERNAL
    }
}
