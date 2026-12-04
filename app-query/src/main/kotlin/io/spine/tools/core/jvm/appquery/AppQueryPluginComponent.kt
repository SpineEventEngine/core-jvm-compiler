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

package io.spine.tools.core.jvm.appquery

import io.spine.tools.compiler.settings.LoadsSettings

/**
 * A part of [AppQueryPlugin] that loads its
 * [settings][io.spine.tools.core.jvm.settings.AppQueries] stored
 * using the canonical name of the plugin class.
 */
internal interface AppQueryPluginComponent : LoadsSettings {

    override val consumerId: String
        get() = AppQueryPlugin.SETTINGS_ID
}
