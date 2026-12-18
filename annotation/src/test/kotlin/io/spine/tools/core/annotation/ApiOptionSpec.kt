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

package io.spine.tools.core.annotation

import com.google.protobuf.BoolValue
import com.google.protobuf.StringValue
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.spine.protobuf.pack
import io.spine.tools.core.annotation.given.apiOption
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("`ApiOption` should")
internal class ApiOptionSpec {

    @Test
    fun `declare file and message options for all API levels`() {
        ApiOption.BETA.fileOption.name shouldBe "beta_all"
        ApiOption.BETA.messageOption.name shouldBe "beta_type"
        ApiOption.BETA.fieldOption?.name shouldBe "beta"

        ApiOption.EXPERIMENTAL.fileOption.name shouldBe "experimental_all"
        ApiOption.EXPERIMENTAL.messageOption.name shouldBe "experimental_type"
        ApiOption.EXPERIMENTAL.fieldOption?.name shouldBe "experimental"

        ApiOption.INTERNAL.fileOption.name shouldBe "internal_all"
        ApiOption.INTERNAL.messageOption.name shouldBe "internal_type"
        ApiOption.INTERNAL.fieldOption?.name shouldBe "internal"

        ApiOption.SPI.fileOption.name shouldBe "SPI_all"
        ApiOption.SPI.messageOption.name shouldBe "SPI_type"
        ApiOption.SPI.serviceOption?.name shouldBe "SPI_service"
    }

    @Test
    fun `not declare options which do not exist at a level`() {
        ApiOption.SPI.fieldOption.shouldBeNull()
        ApiOption.BETA.serviceOption.shouldBeNull()
        ApiOption.EXPERIMENTAL.serviceOption.shouldBeNull()
        ApiOption.INTERNAL.serviceOption.shouldBeNull()
    }

    @Nested inner class
    `find a matching option` {

        private fun byName(name: String) = ApiOption.findMatching(apiOption(name))

        @Test
        fun `by a file-level option name`() {
            byName("beta_all") shouldBe ApiOption.BETA
            byName("internal_all") shouldBe ApiOption.INTERNAL
        }

        @Test
        fun `by a message-level option name`() {
            byName("experimental_type") shouldBe ApiOption.EXPERIMENTAL
            byName("SPI_type") shouldBe ApiOption.SPI
        }

        @Test
        fun `by a field-level option name`() {
            byName("beta") shouldBe ApiOption.BETA
            byName("experimental") shouldBe ApiOption.EXPERIMENTAL
            byName("internal") shouldBe ApiOption.INTERNAL
        }

        @Test
        fun `by a service-level option name`() {
            byName("SPI_service") shouldBe ApiOption.SPI
        }

        @Test
        fun `returning 'null' for a non-API option`() {
            byName("deprecated").shouldBeNull()
        }
    }

    @Nested inner class
    `tell if an option value is 'true'` {

        @Test
        fun `for a packed 'true' value`() {
            BoolValue.of(true).pack().isTrue().shouldBeTrue()
        }

        @Test
        fun `for a packed 'false' value`() {
            BoolValue.of(false).pack().isTrue().shouldBeFalse()
        }

        @Test
        fun `for a non-boolean value`() {
            StringValue.of("yes").pack().isTrue().shouldBeFalse()
        }
    }
}
