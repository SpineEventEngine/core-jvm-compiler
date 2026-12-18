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

package io.spine.tools.core.jvm.annotation

import io.spine.annotation.Beta
import io.spine.annotation.Experimental
import io.spine.annotation.Internal
import io.spine.annotation.SPI
import io.spine.tools.core.annotation.ApiAnnotationsPlugin
import io.spine.tools.core.jvm.PluginTestSetup
import java.nio.file.Path
import kotlin.io.path.Path

/**
 * Abstract base for [ApiAnnotationsPlugin] tests.
 *
 * The setup mimics the settings written for the plugin by
 * the CoreJvm Compiler Gradle plugin: standard Spine annotation types and,
 * optionally, patterns for annotating classes and methods as `internal`.
 */
internal abstract class AnnotationPluginTestSetup(
    private val internalClassPatterns: List<String> = listOf(),
    private val internalMethodNames: List<String> = listOf()
) : PluginTestSetup<Settings>(ApiAnnotationsPlugin(), ApiAnnotationsPlugin.SETTINGS_ID) {

    /**
     * The directory with the Java code generated for the fixture proto files.
     */
    val generatedPackage: Path = Path("given/annotation")

    override fun createSettings(projectDir: Path): Settings = settings {
        annotationTypes = SettingsKt.annotationTypes {
            experimental = Experimental::class.java.canonicalName
            beta = Beta::class.java.canonicalName
            spi = SPI::class.java.canonicalName
            internal = Internal::class.java.canonicalName
        }
        internalClassPattern.addAll(this@AnnotationPluginTestSetup.internalClassPatterns)
        internalMethodName.addAll(this@AnnotationPluginTestSetup.internalMethodNames)
    }

    fun generateCode(projectDir: Path) {
        runPipeline(projectDir)
    }

    /**
     * Obtains the code of the Java file generated for the type with the given simple name.
     */
    fun code(simpleName: String): String =
        file(generatedPackage.resolve("$simpleName.java")).code()
}

/**
 * The `@Internal` annotation line added to the generated code.
 */
internal const val INTERNAL = "@io.spine.annotation.Internal"

/**
 * The `@Beta` annotation line added to the generated code.
 */
internal const val BETA = "@io.spine.annotation.Beta"

/**
 * The `@Experimental` annotation line added to the generated code.
 */
internal const val EXPERIMENTAL = "@io.spine.annotation.Experimental"

/**
 * The `@SPI` annotation line added to the generated code.
 */
internal const val SPI_ANNOTATION = "@io.spine.annotation.SPI"
