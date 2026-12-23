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

import io.spine.tools.core.jvm.gradle.CoreJvmOptions
import io.spine.tools.gradle.root.RootPlugin
import io.spine.tools.gradle.root.rootExtension
import java.io.File
import org.gradle.api.Project
import org.gradle.testfixtures.ProjectBuilder

/**
 * Creates a Gradle project in the given directory.
 */
internal fun newProject(dir: File? = null, parent: Project? = null): Project {
    val builder = ProjectBuilder.builder()
    dir?.let { builder.withProjectDir(it) }
    parent?.let { builder.withParent(it) }
    return builder.build()
}

/**
 * Registers the `coreJvm` extension in this project the way
 * the CoreJvm Gradle plugin does it.
 */
internal fun Project.createCoreJvmOptions(): CoreJvmOptions {
    pluginManager.apply(RootPlugin::class.java)
    return rootExtension.extensions.create(CoreJvmOptions.NAME, CoreJvmOptions::class.java)
}
