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

package io.spine.core.jvm.marker

import com.google.protobuf.Empty
import io.spine.tools.core.jvm.PluginTestSetup
import io.spine.tools.core.jvm.marker.MarkerPlugin
import java.nio.file.Path
import org.junit.jupiter.api.io.TempDir

/**
 * Abstract base for [MarkerPlugin] tests.
 *
 * The plugin does not have settings.
 *
 * The class exposes properties common for tests based on proto types
 * generated in response to files under `testFixtures/proto/given/types`.
 */
internal abstract class MarkerPluginTestSetup : PluginTestSetup<Empty>(MarkerPlugin(), "") {

    /**
     * The directory of the Java package generated for proto types in `animals.proto` and
     * their siblings of the same "domain".
     */
    internal val animalDir = "io/spine/tools/core/jvm/marker/given/animal"

    /**
     * The package corresponding to [animalDir].
     */
    internal val animalPackage = animalDir.replace('/', '.')

    override fun createSettings(projectDir: Path): Empty = Empty.getDefaultInstance()

    fun generateCode(@TempDir projectDir: Path) {
        runPipeline(projectDir)
    }
}
