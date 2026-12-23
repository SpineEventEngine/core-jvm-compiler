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
import io.kotest.matchers.string.shouldContain
import io.spine.base.EventMessage
import io.spine.string.count
import io.spine.tools.core.jvm.signal.SignalPluginTestSetup.Companion.FIELD_CLASS_SIGNATURE
import io.spine.tools.java.reference
import java.nio.file.Path
import kotlin.io.path.Path
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

@DisplayName("`EventRenderer` should")
internal class EventRendererSpec {

    companion object : SignalPluginTestSetup() {

        lateinit var eventCode: String

        @BeforeAll
        @JvmStatic
        fun setup(@TempDir projectDir: Path) {
            runPipeline(projectDir)
            val sourceFile = file(Path("$JAVA_SRC_DIR/event/ScanningStarted.java"))
            eventCode = sourceFile.code()
        }
    }

    @Test
    fun `add 'EventMessage' interface`() {
        eventCode shouldContain "${EventMessage::class.java.reference} {"
    }

    @Test
    fun `render the 'Field' class`() {
        // See that we add the `Field` class only once.
        eventCode.count(FIELD_CLASS_SIGNATURE) shouldBe 1
    }
}
