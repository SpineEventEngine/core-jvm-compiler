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

import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.spine.annotation.Beta
import io.spine.annotation.Experimental
import io.spine.annotation.Internal
import io.spine.annotation.SPI
import io.spine.tools.compiler.jvm.style.javaCodeStyleDefaults
import io.spine.tools.core.jvm.gradle.given.createCoreJvmOptions
import io.spine.tools.core.jvm.gradle.given.newProject
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("`CoreJvmOptions` should")
internal class CoreJvmOptionsSpec {

    private lateinit var options: CoreJvmOptions

    @BeforeEach
    fun createOptions() {
        val project = newProject()
        options = project.createCoreJvmOptions()
        options.injectProject(project)
    }

    @Test
    fun `provide the extension name`() {
        CoreJvmOptions.NAME shouldBe "coreJvm"
        CoreJvmOptions.name() shouldBe CoreJvmOptions.NAME
    }

    @Test
    fun `obtain default paths of a project`() {
        val project = newProject()
        CoreJvmOptions.def(project).path() shouldBe project.projectDir.toPath()
    }

    @Test
    fun `use the default Java code style`() {
        options.style.get() shouldBe javaCodeStyleDefaults()
    }

    @Test
    fun `expose compiler settings after project injection`() {
        options.compiler.shouldNotBeNull()
        var configured = false
        options.compiler {
            configured = true
        }
        configured shouldBe true
    }

    @Nested inner class
    `configure annotation settings` {

        @Test
        fun `using standard annotation types by default`() {
            val types = options.annotation.types
            types.experimental.get() shouldBe Experimental::class.java.canonicalName
            types.beta.get() shouldBe Beta::class.java.canonicalName
            types.spi.get() shouldBe SPI::class.java.canonicalName
            types.internal.get() shouldBe Internal::class.java.canonicalName
        }

        @Test
        fun `via the 'annotation' action`() {
            options.annotation {
                it.internalClassPatterns.set(listOf(".*Internal.*"))
            }
            options.annotation.internalClassPatterns.get() shouldBe listOf(".*Internal.*")
        }

        @Test
        fun `via the 'generateAnnotations' action`() {
            options.generateAnnotations {
                it.internalMethodNames.set(listOf("getValue"))
            }
            options.annotation.internalMethodNames.get() shouldBe listOf("getValue")
        }

        @Test
        fun `via the 'types' action`() {
            options.annotation.types {
                it.internal.set("custom.Internal")
            }
            options.annotation.types.internal.get() shouldBe "custom.Internal"
        }
    }
}
