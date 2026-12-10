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

package io.spine.tools.core.jvm.routing.gradle

import io.spine.tools.core.jvm.gradle.SPINE_TOOLS_GROUP
import io.spine.tools.meta.LazyDependency
import io.spine.tools.meta.LazyMeta
import io.spine.tools.meta.Module

/**
 * The metadata of the `core-jvm-routing` module loaded from resources.
 *
 * The resource is created by the `io.spine.artifact-meta` Gradle plugin applied
 * to the project of the module.
 */
internal object Meta : LazyMeta(Module(SPINE_TOOLS_GROUP, "core-jvm-routing")) {

    /**
     * The version of the module.
     */
    val version: String
        get() = meta.version

    /**
     * The dependency of the module on the CoreJvm server.
     */
    val server = LazyDependency(this, Module("io.spine", "spine-server"))
}
