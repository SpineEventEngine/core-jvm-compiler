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

@file:JvmName("StubResolution")

package io.spine.tools.core.jvm

import java.io.File
import org.gradle.api.Project

/**
 * The name of the system property holding the path to the local Maven
 * repository with the third-party artifacts stub projects resolve.
 *
 * The repository is prepared by the `prepareStubRepo` task of the
 * test-hosting module, which copies the artifacts from the dependency
 * cache of the enclosing build.
 */
const val STUB_REPOSITORY_PROPERTY: String = "stub.repository"

/**
 * The local Maven repository with the third-party artifacts stub projects
 * resolve, or `null` if the test-hosting module does not prepare one.
 *
 * @see STUB_REPOSITORY_PROPERTY
 */
val stubRepository: File?
    get() = System.getProperty(STUB_REPOSITORY_PROPERTY)
        ?.takeIf { it.isNotBlank() }
        ?.let(::File)

/**
 * Forbids this stub project to resolve dependencies via the network.
 *
 * A project created via [org.gradle.testfixtures.ProjectBuilder] cannot
 * reuse the dependency cache of the machine: `ProjectBuilder` replaces
 * the persistent caches with empty in-memory ones (see
 * `TestGlobalScopeServices.createCacheFactory` in Gradle). Every resolution
 * performed by such a project would therefore fetch the whole dependency
 * graph from remote repositories anew on each test run. Under the
 * consumption limits of Maven Central, such traffic gets the whole machine
 * blocked with HTTP 429 responses.
 *
 * Stub projects must instead resolve from local repositories only:
 * `mavenLocal()` and [the stub repository][stubRepository] prepared by
 * the enclosing build.
 *
 * A resolution failing with "No cached version available for offline mode"
 * signals that a stub project requires an artifact these repositories do
 * not serve; add the artifact to the `stubRepoDeps` configuration of
 * the test-hosting module.
 *
 * Call right after the project is built, before any dependency resolution.
 *
 * @see <a href="https://central.sonatype.org/faq/429-error/">Maven Central
 *   consumption limits</a>
 */
fun Project.forbidNetworkResolution() {
    gradle.startParameter.isOffline = true
}
