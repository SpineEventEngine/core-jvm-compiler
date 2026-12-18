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

package io.spine.tools.core.jvm.uuid

import io.kotest.matchers.shouldBe
import io.spine.base.UuidValue
import io.spine.tools.compiler.jvm.render.ImplementInterface
import io.spine.tools.compiler.jvm.render.superInterface
import io.spine.tools.core.jvm.implementsInterface
import io.spine.tools.java.reference
import java.nio.file.Path
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

@DisplayName("Codegen for implementing `UuidValue` should")
internal class ImplementUuidValueSpec {

    companion object : UuidPluginTestSetup(
        actionClass = ImplementInterface::class.java,
        parameter = superInterface { name = UuidValue::class.java.reference }
    ) {

        @BeforeAll
        @JvmStatic
        fun setup(@TempDir projectDir: Path) = generateCode(projectDir)
    }

    @Test
    fun `make a message implement 'UuidValue'`() {
        implementsInterface(generatedCode, UuidValue::class.java) shouldBe true
    }
}
