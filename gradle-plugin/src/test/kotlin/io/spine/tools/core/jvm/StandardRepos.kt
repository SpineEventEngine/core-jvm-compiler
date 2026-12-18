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

@file:JvmName("StandardRepos")

package io.spine.tools.core.jvm

import java.net.URI
import org.gradle.api.artifacts.dsl.RepositoryHandler

/**
 * Adds the standard Maven repositories to the receiver [RepositoryHandler].
 *
 * This is analogous to the eponymous method in the build scripts with the exception that this
 * method is available at the module's test runtime.
 *
 * The list opens with [the stub repository][stubRepository] — a local Maven
 * repository with the third-party artifacts resolved by stub projects, which
 * the `prepareStubRepo` task of this module assembles from the dependency
 * cache of the enclosing build. Together with `mavenLocal()`, it serves
 * the [network-less resolution][forbidNetworkResolution] of stub projects.
 *
 * Note that not all the Maven repositories may be added to the test projects, but only those that
 * are required for tests. We are not trying to keep these repositories is perfect synchrony with
 * the ones defined in build scripts.
 */
fun RepositoryHandler.applyStandard() {
    stubRepository?.let { repoDir ->
        maven {
            it.url = repoDir.toURI()
            // The repository holds plain artifact files without POMs.
            it.metadataSources { sources ->
                sources.artifact()
            }
        }
    }
    mavenLocal()
    mavenCentral()
    val registryBaseUrl = "https://europe-maven.pkg.dev/spine-event-engine"
    maven {
        it.url = URI("$registryBaseUrl/releases")
    }
    maven {
        it.url = URI("$registryBaseUrl/snapshots")
    }
}
