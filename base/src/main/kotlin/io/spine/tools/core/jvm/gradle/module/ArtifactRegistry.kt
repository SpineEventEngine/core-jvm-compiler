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

package io.spine.tools.core.jvm.gradle.module

import io.spine.annotation.VisibleForTesting
import org.gradle.api.artifacts.dsl.RepositoryHandler
import org.gradle.api.artifacts.repositories.MavenArtifactRepository
import org.gradle.kotlin.dsl.maven

/**
 * Custom Maven repository that hosts Spine SDK artifacts.
 */
@VisibleForTesting
@Suppress("ConstPropertyName")
public object ArtifactRegistry {

    private const val baseUrl: String = "https://europe-maven.pkg.dev/spine-event-engine"

    /**
     * The URL of the repository with releases.
     */
    @VisibleForTesting
    public const val releases: String = "$baseUrl/releases"

    /**
     * The URL of the repository with snapshots.
     */
    @VisibleForTesting
    public const val snapshots: String = "$baseUrl/snapshots"

    /**
     * Adds the releases repository that handles Spine-only artifacts.
     */
    context(handler: RepositoryHandler)
    internal fun releases() {
        handler.maven(releases).includeSpineOnly()
    }

    /**
     * Adds the snapshots repository that handles Spine-only artifacts.
     */
    context(handler: RepositoryHandler)
    internal fun snapshots() {
        handler.maven(snapshots).includeSpineOnly()
    }
}

/**
 * Narrows down the search for this repository to Spine-related artifact groups.
 */
private fun MavenArtifactRepository.includeSpineOnly() {
    content {
        it.includeGroupByRegex("io\\.spine.*")
    }
}
