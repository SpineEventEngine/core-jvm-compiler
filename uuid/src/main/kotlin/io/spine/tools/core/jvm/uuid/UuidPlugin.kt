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

package io.spine.tools.core.jvm.uuid

import io.spine.tools.compiler.plugin.Plugin

/**
 * Discovers [UuidValue][io.spine.base.UuidValue] message types and renders the code
 * according to the settings specified in
 * [io.spine.tools.core.jvm.gradle.settings.CoreJvmCompilerSettings.forUuids] clause.
 */
public class UuidPlugin : Plugin(
    reactions = setOf(UuidValueDiscovery()),
    views = setOf(UuidMessageView::class.java),
    renderers = listOf(UuidActionRenderer())
) {
    public companion object {

        /**
         * The ID for obtaining settings for the plugin.
         */
        public val SETTINGS_ID: String = UuidPlugin::class.java.canonicalName
    }
}
