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

package io.spine.tools.core.jvm.routing.processor

import com.tschuchort.compiletesting.KotlinCompilation
import io.spine.logging.testing.ConsoleTap
import io.spine.server.route.Route
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach

/**
 * Abstract base for tests checking handling compilation of the [Route] annotation.
 *
 * The tests use types from the Protobuf code generated for the `given.devices` proto package.
 *
 * @see newCompilation
 */
@OptIn(ExperimentalCompilerApi::class) // For `KotlinCompilation` and its results.
sealed class RouteCompilationTest {

    companion object {

        /**
         * Suppress excessive console output produced by [KotlinCompilation.compile].
         *
         * @see <a href="https://github.com/google/ksp/issues/1687">Related issue</a>
         * @see KotlinCompilation.compileSilently
         */
        @BeforeAll
        @JvmStatic
        fun redirectStreams() {
            ConsoleTap.install()
        }
    }
    protected lateinit var compilation: KotlinCompilation

    @BeforeEach
    fun prepareCompilation() {
        compilation = newCompilation(RouteProcessorProvider())
    }
}
