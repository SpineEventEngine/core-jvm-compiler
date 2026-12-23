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

package io.spine.tools.core.jvm.comparable

import io.spine.tools.compiler.plugin.Plugin

/**
 * Looks for messages with `compare_by` option and applies render actions specified in
 * [io.spine.tools.core.jvm.gradle.settings.CoreJvmCompilerSettings.forComparables].
 *
 * The default list of actions is configured in
 * [ComparableSettings][io.spine.tools.core.jvm.gradle.settings.ComparableSettings].
 */
public class ComparablePlugin : Plugin(
    reactions = setOf(ComparableMessageDiscovery()),
    views = setOf(ComparableMessageView::class.java),
    renderers = listOf(ComparableActionsRenderer())
) {
    public companion object {

        /**
         * Settings ID for this plugin.
         */
        public val SETTINGS_ID: String = ComparablePlugin::class.java.canonicalName
    }
}
