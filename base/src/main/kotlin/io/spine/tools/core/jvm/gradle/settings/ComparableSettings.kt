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

package io.spine.tools.core.jvm.gradle.settings

import io.spine.tools.core.jvm.settings.Comparables
import io.spine.tools.core.jvm.settings.comparables
import io.spine.tools.core.jvm.settings.noParameter
import org.gradle.api.Project

/**
 * Code generation settings for messages that have `compare_by` option.
 */
public class ComparableSettings(project: Project) :
    SettingsWithActions<Comparables>(project, DEFAULT_ACTIONS) {

    override fun toProto(): Comparables = comparables {
        actions = actions()
    }

    private companion object {

        /**
         * The package to which the default action classes belong.
         */
        private const val PKG = "io.spine.tools.core.jvm.comparable.action"

        /**
         * The actions applied by default to comparable messages.
         */
        private val DEFAULT_ACTIONS = mapOf(
            "$PKG.AddComparator" to noParameter,
            "$PKG.AddCompareTo" to noParameter,
            "$PKG.ImplementComparable" to noParameter,
        )
    }
}
