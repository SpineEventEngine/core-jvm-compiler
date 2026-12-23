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

package io.spine.tools.core.jvm.gradle.given

/**
 * The Maven repositories that host Spine SDK artifacts.
 */
@Suppress("ConstPropertyName")
internal object ArtifactRegistry {

    private const val baseUrl: String = "https://europe-maven.pkg.dev/spine-event-engine"

    /**
     * The URL of the repository with releases.
     */
    const val releases: String = "$baseUrl/releases"

    /**
     * The URL of the repository with snapshots.
     */
    const val snapshots: String = "$baseUrl/snapshots"
}
