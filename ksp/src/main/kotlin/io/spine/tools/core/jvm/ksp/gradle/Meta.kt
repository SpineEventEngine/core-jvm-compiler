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

package io.spine.tools.core.jvm.ksp.gradle

import io.spine.tools.core.jvm.gradle.SPINE_TOOLS_GROUP
import io.spine.tools.meta.LazyDependency
import io.spine.tools.meta.LazyMeta
import io.spine.tools.meta.Module

/**
 * Dependencies of the `core-jvm-ksp` module stored in `artifactMeta` resources.
 */
internal object Meta : LazyMeta(Module(SPINE_TOOLS_GROUP, "core-jvm-ksp")) {

    /**
     * The Maven coordinates of Google Auto Service annotations that
     * we add as `compileOnly` dependency to
     * the source sets of the project to which a [KspBasedPlugin] is applied.
     */
    val autoServiceAnnotations = LazyDependency(
        this,
        Module("com.google.auto.service", "auto-service-annotations")
    )

    /**
     * The Maven coordinates for the Auto Service processor for Kotlin.
     */
    val autoServiceKspProcessor = LazyDependency(
        this,
        Module("dev.zacsweers.autoservice", "auto-service-ksp")
    )
}
