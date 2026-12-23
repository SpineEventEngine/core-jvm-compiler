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

import org.gradle.api.logging.Logger

/**
 * The prefix for logging messages produced by CoreJvm Compiler Gradle plugins.
 */
public const val LOG_PREFIX: String = "[CoreJvm Compiler] "

/**
 * Logs the [message] at the `INFO` level with the [prefix][LOG_PREFIX].
 */
public fun Logger.info(message: () -> String) {
    if (isInfoEnabled) {
        info(LOG_PREFIX + message())
    }
}

/**
 * Logs the [message] at the `WARN` level with the [prefix][LOG_PREFIX].
 */
public fun Logger.warn(message: () -> String) {
    if (isWarnEnabled) {
        warn(LOG_PREFIX + message())
    }
}

/**
 * Logs the [message] at the `DEBUG` level with the [prefix][LOG_PREFIX].
 */
public fun Logger.debug(message: () -> String) {
    if (isDebugEnabled) {
        debug(LOG_PREFIX + message())
    }
}
