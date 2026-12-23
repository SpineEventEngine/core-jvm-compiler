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

import io.kotest.matchers.shouldBe
import io.spine.tools.compiler.ast.File
import io.spine.tools.compiler.ast.Option
import io.spine.tools.core.annotation.given.apiOption
import io.spine.tools.core.annotation.given.testFile
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Extensions for `WithOptions` should")
internal class WithOptionsSpec {

    private val options = listOf(apiOption("internal_all"))

    /**
     * A stub implementation backed by fixed values.
     */
    private val withOptions = object : WithOptions {
        override fun getOptionList(): List<Option> = options
        override fun getFile(): File = testFile
    }

    @Test
    fun `provide a shortcut for the option list`() {
        withOptions.optionList shouldBe options
    }

    @Test
    fun `provide a shortcut for the file`() {
        withOptions.file shouldBe testFile
    }
}
