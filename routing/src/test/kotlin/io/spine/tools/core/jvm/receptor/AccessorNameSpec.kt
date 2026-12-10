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

package io.spine.tools.core.jvm.receptor

import io.kotest.matchers.shouldBe
import io.spine.server.model.PropertyAccessor.GETTER
import io.spine.server.model.PropertyAccessor.SETTER
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Checks the names given to the methods of accessors when KSP does not provide them.
 */
@DisplayName("The default JVM name of an accessor should")
internal class AccessorNameSpec {

    @Test
    fun `have a prefix before the capitalized name of the property`() {
        GETTER.defaultJvmName("status") shouldBe "getStatus"
        SETTER.defaultJvmName("status") shouldBe "setStatus"
    }

    @Test
    fun `keep the first character which is not a lowercase Latin letter`() {
        GETTER.defaultJvmName("_status") shouldBe "get_status"
        SETTER.defaultJvmName("état") shouldBe "setétat"
    }

    @Test
    fun `follow the convention for the 'is' prefix`() {
        GETTER.defaultJvmName("isReady") shouldBe "isReady"
        SETTER.defaultJvmName("isReady") shouldBe "setReady"
        GETTER.defaultJvmName("is2nd") shouldBe "is2nd"
        SETTER.defaultJvmName("is2nd") shouldBe "set2nd"
        GETTER.defaultJvmName("isÉtat") shouldBe "isÉtat"
        SETTER.defaultJvmName("isÉtat") shouldBe "setÉtat"
    }

    @Test
    fun `not take the start of a word for the 'is' prefix`() {
        GETTER.defaultJvmName("issue") shouldBe "getIssue"
        SETTER.defaultJvmName("issue") shouldBe "setIssue"
        GETTER.defaultJvmName("is") shouldBe "getIs"
        SETTER.defaultJvmName("is") shouldBe "setIs"
    }
}
