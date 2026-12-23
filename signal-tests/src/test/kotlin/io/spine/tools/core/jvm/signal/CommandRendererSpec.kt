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

import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.spine.base.CommandMessage
import io.spine.tools.core.jvm.signal.SignalPluginTestSetup.Companion.FIELD_CLASS_SIGNATURE
import io.spine.tools.java.reference
import java.nio.file.Path
import kotlin.io.path.Path
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

@DisplayName("`CommandRenderer` should")
internal class CommandRendererSpec {

    companion object : SignalPluginTestSetup() {

        lateinit var commandCode: String

        @BeforeAll
        @JvmStatic
        fun setup(@TempDir projectDir: Path) {
            runPipeline(projectDir)
            val sourceFile = file(Path("$JAVA_SRC_DIR/command/StartScanning.java"))
            commandCode = sourceFile.code()
        }
    }

    @Test
    fun `add 'CommandMessage' interface`() {
        commandCode shouldContain "${CommandMessage::class.java.reference} {"
    }

    @Test
    fun `not generate nested 'Field' class`() {
        commandCode shouldNotContain FIELD_CLASS_SIGNATURE
    }
}
