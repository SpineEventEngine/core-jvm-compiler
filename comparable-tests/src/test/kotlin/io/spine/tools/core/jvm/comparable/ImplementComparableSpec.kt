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

package io.spine.tools.core.jvm.comparable

import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.spine.tools.core.jvm.comparable.action.ImplementComparable
import io.spine.tools.core.jvm.comparable.given.Account
import io.spine.tools.core.jvm.comparable.given.AccountId
import java.nio.file.Path
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

@DisplayName("`ImplementComparable` should")
internal class ImplementComparableSpec {

    companion object : ComparablePluginTestSetup(ImplementComparable::class) {

        @BeforeAll
        @JvmStatic
        fun setup(@TempDir projectDir: Path) = runPipeline(projectDir)
    }

    @Test
    fun `mark messages with the option as 'Comparable'`() {
        val message = Account.getDescriptor().name
        val psiClass = generatedCodeOf(message)
        val implementList = psiClass.implementsList
        implementList.shouldNotBeNull()
        implementList.text shouldContain "java.lang.Comparable<$message>"
    }

    @Test
    fun `ignore messages without the corresponding option`() {
        val message = AccountId.getDescriptor().name
        val psiClass = generatedCodeOf(message)
        val implementList = psiClass.implementsList
        implementList.shouldNotBeNull()
        implementList.text shouldNotContain "java.lang.Comparable<$message>"
    }
}
