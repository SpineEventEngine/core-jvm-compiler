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

package io.spine.tools.core.jvm.gradle

import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.matchers.shouldBe
import org.gradle.api.logging.Logging
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Extensions for Gradle `Logger` should")
internal class LoggerExtsSpec {

    private val logger = Logging.getLogger(LoggerExtsSpec::class.java)

    @Test
    fun `expose the logging prefix`() {
        LOG_PREFIX shouldBe "[CoreJvm Compiler] "
    }

    @Test
    fun `log messages of supported levels without failure`() {
        shouldNotThrowAny {
            logger.info { "info message" }
            logger.warn { "warn message" }
            logger.debug { "debug message" }
        }
    }
}
