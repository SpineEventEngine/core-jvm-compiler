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

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.string.shouldContain
import io.spine.tools.core.jvm.comparable.action.AddCompareTo
import io.spine.tools.core.jvm.comparable.given.Account
import io.spine.tools.core.jvm.comparable.given.AccountId
import io.spine.tools.psi.java.method
import java.nio.file.Path
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

@DisplayName("`AddCompareTo` should")
internal class AddCompareToSpec {

    companion object : ComparablePluginTestSetup(AddCompareTo::class) {

        @BeforeAll
        @JvmStatic
        fun setup(@TempDir projectDir: Path) = runPipeline(projectDir)
    }

    @Test
    fun `add the method to a message with the option`() {
        val message = Account.getDescriptor().name
        val psiClass = generatedCodeOf(message)
        val method = psiClass.method("compareTo")
        val expected = """
        |    @Override
        |    public int compareTo($message other) {
        |        return comparator.compare(this, other);
        |    }
        """.trimMargin()
        method.shouldNotBeNull()
        method.text shouldContain expected
    }

    @Test
    fun `ignore messages without the option`() {
        val message = AccountId.getDescriptor().name
        val cls = generatedCodeOf(message)
        val method = cls.findMethodsByName("compareTo")
        method.shouldBeEmpty()
    }
}
