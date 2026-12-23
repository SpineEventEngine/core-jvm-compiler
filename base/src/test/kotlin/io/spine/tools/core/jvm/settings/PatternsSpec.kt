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

package io.spine.tools.core.jvm.settings

import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.spine.tools.compiler.ast.FilePatternFactory
import io.spine.tools.compiler.protobuf.toMessageType
import io.spine.tools.core.jvm.given.base.Farm
import io.spine.tools.proto.code.protoTypeName
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("`Patterns` should")
internal class PatternsSpec {

    private val farm = Farm.getDescriptor().toMessageType()
    private val farmName = "given.base.Farm"

    @Nested inner class
    `match a pattern by` {

        @Test
        fun `the file of the type`() {
            val matching = pattern {
                file = FilePatternFactory.suffix("farm.proto")
            }
            val nonMatching = pattern {
                file = FilePatternFactory.suffix("barn.proto")
            }
            matching.matches(farm).shouldBeTrue()
            nonMatching.matches(farm).shouldBeFalse()
        }

        @Test
        fun `the type pattern`() {
            val matching = pattern {
                type = typePattern {
                    expectedType = protoTypeName { value = farmName }
                }
            }
            matching.matches(farm).shouldBeTrue()
        }

        @Test
        fun `nothing when the kind is not set`() {
            Pattern.getDefaultInstance().matches(farm).shouldBeFalse()
        }
    }

    @Nested inner class
    `match a type pattern by` {

        @Test
        fun `the expected type name`() {
            val matching = typePattern {
                expectedType = protoTypeName { value = farmName }
            }
            val nonMatching = typePattern {
                expectedType = protoTypeName { value = "given.base.Unknown" }
            }
            matching.matches(farm).shouldBeTrue()
            nonMatching.matches(farm).shouldBeFalse()
        }

        @Test
        fun `a regular expression`() {
            val matching = typePattern { regex = ".*base\\.F.*" }
            val nonMatching = typePattern { regex = ".*base\\.B.*" }
            matching.matches(farm).shouldBeTrue()
            nonMatching.matches(farm).shouldBeFalse()
        }

        @Test
        fun `nothing when the value is not set`() {
            TypePattern.getDefaultInstance().matches(farm).shouldBeFalse()
        }
    }
}
