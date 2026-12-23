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

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.spine.tools.compiler.ast.fieldName
import io.spine.tools.compiler.jvm.ClassName
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`FieldAccessors` should")
internal class FieldAccessorsSpec {

    private val className = ClassName("given.test", "Sample")
    private val field = fieldName { value = "my_field" }
    private val insertionPoint = FieldAccessors(className, field)

    private val code = """
        package given.test;

        public class Sample {

            public String getMyField() { return ""; }

            public Sample setMyField(String value) { return this; }

            public int getOther() { return 0; }
        }
        """.trimIndent()

    @Test
    fun `have no label`() {
        insertionPoint.label shouldBe ""
    }

    @Test
    fun `locate all accessor methods of the field`() {
        insertionPoint.locate(code) shouldHaveSize 2
    }

    @Test
    fun `fail when the class is not present in the code`() {
        val otherClass = FieldAccessors(ClassName("given.test", "Missing"), field)
        val exception = shouldThrow<IllegalStateException> {
            otherClass.locate(code)
        }
        exception.message shouldContain "Unable to find the class"
    }

    @Test
    fun `fail when the field has no accessors`() {
        val unknownField = FieldAccessors(className, fieldName { value = "unknown_field" })
        val exception = shouldThrow<IllegalStateException> {
            unknownField.locate(code)
        }
        exception.message shouldContain "Unable to find getter(s)"
    }
}
