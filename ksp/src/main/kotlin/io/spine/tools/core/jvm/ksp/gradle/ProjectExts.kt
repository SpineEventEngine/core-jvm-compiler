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

import com.google.devtools.ksp.gradle.KspAATask
import io.spine.tools.code.SourceSetName
import io.spine.tools.gradle.project.sourceSetNames
import org.gradle.api.Project

/**
 * Lists KSP tasks found in this project for its source sets.
 */
public fun Project.kspTasks(): Map<SourceSetName, KspAATask> {
    val withNulls = sourceSetNames.associateWith { ssn ->
        val kspTaskName = KspTaskName(ssn)
        tasks.findByName(kspTaskName.value())
    }
    val result = withNulls.filterValues { it != null }
        .mapValues { it.value!! as KspAATask }
    return result
}
