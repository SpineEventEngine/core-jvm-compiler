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

package io.spine.tools.core.jvm.signal

import io.kotest.matchers.shouldBe
import io.spine.base.RejectionMessage
import io.spine.string.Indent.Companion.defaultJavaIndent
import io.spine.string.count
import io.spine.tools.core.jvm.signal.SignalPluginTestSetup.Companion.FIELD_CLASS_SIGNATURE
import io.spine.tools.java.reference
import java.nio.file.Path
import kotlin.io.path.Path
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

@DisplayName("`RejectionRenderer` should")
internal class RejectionRendererSpec {

    companion object : SignalPluginTestSetup() {

        /**
         * The number of rejections declared in `given/signals/rejections.proto`.
         */
        const val DECLARED_REJECTIONS = 7

        lateinit var rejectionCode: String

        @BeforeAll
        @JvmStatic
        fun setup(@TempDir projectDir: Path) {
            runPipeline(projectDir)
            val sourceFile = file(Path("$JAVA_SRC_DIR/rejection/Rejections.java"))
            rejectionCode = sourceFile.code()
        }
    }

    @Test
    fun `add 'RejectionMessage' interface`() {
        rejectionCode.count(
            "${RejectionMessage::class.java.reference} {"
        ) shouldBe DECLARED_REJECTIONS
    }

    @Test
    fun `render the 'Field' class for each rejection message`() {
        // Ensure that the `Field` classes are nested under the corresponding
        // rejection message types.
        val decl = defaultJavaIndent.repeat(2) + FIELD_CLASS_SIGNATURE
        rejectionCode.count(decl) shouldBe DECLARED_REJECTIONS
    }
}
