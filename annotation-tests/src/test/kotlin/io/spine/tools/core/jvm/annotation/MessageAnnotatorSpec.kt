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
import io.kotest.matchers.string.shouldContainOnlyOnce
import io.kotest.matchers.string.shouldNotContain
import java.nio.file.Path
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

@DisplayName("`MessageAnnotator` should")
internal class MessageAnnotatorSpec {

    companion object : AnnotationPluginTestSetup() {

        @BeforeAll
        @JvmStatic
        fun setup(@TempDir projectDir: Path) {
            generateCode(projectDir)
        }
    }

    @Nested inner class
    `annotate top-level message classes` {

        @Test
        fun `with 'Internal' when '(internal_all) = true'`() {
            code("Probe") shouldContain INTERNAL
            code("Sonde") shouldContain INTERNAL
        }

        @Test
        fun `with 'Beta' when '(beta_all) = true'`() {
            code("BetaThing") shouldContain BETA
        }

        @Test
        fun `with 'Experimental' when '(experimental_all) = true'`() {
            code("ExperimentalThing") shouldContain EXPERIMENTAL
        }

        @Test
        fun `with 'SPI' when '(SPI_all) = true'`() {
            code("SpiMessage") shouldContain SPI_ANNOTATION
        }
    }

    @Test
    fun `annotate 'MessageOrBuilder' interfaces`() {
        code("ProbeOrBuilder") shouldContain INTERNAL
        code("BetaThingOrBuilder") shouldContain BETA
    }

    @Test
    fun `annotate a message only once for semantically equal options`() {
        code("DoubleMarked") shouldContainOnlyOnce INTERNAL
    }

    @Test
    fun `not annotate messages without API level options`() {
        code("PlainOne") shouldNotContain INTERNAL
        code("PlainOne") shouldNotContain BETA
    }

    @Test
    fun `not annotate a message reverting the file-wide option`() {
        code("Reverting") shouldNotContain INTERNAL
        code("RevertingOrBuilder") shouldNotContain INTERNAL
    }

    @Test
    fun `not annotate types nested in an outer class annotated via the file-wide option`() {
        val code = code("OuterInternal")
        // The outer class itself carries the annotation...
        code.substringBefore("class OuterInternal") shouldContain INTERNAL
        // ...so the nested types do not repeat it.
        code.substringAfter("class OuterInternal") shouldNotContain INTERNAL
    }
}
