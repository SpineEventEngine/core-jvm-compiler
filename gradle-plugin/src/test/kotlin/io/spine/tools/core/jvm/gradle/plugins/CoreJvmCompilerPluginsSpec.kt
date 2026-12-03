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

package io.spine.tools.core.jvm.gradle.plugins

import io.kotest.matchers.shouldBe
import io.spine.tools.core.annotation.ApiAnnotationsPlugin
import io.spine.tools.core.jvm.appquery.AppQueryPlugin
import io.spine.tools.core.jvm.comparable.ComparablePlugin
import io.spine.tools.core.jvm.entity.EntityPlugin
import io.spine.tools.core.jvm.marker.MarkerPlugin
import io.spine.tools.core.jvm.mgroup.MessageGroupPlugin
import io.spine.tools.core.jvm.signal.SignalPlugin
import io.spine.tools.core.jvm.signal.rejection.RThrowablePlugin
import io.spine.tools.core.jvm.uuid.UuidPlugin
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Guards [CoreJvmCompilerPlugins] against the drift from the classes it names.
 *
 * The production code of this module refers to the Compiler plugins by name
 * only, so a rename or a move of a plugin class would not fail its
 * compilation. The code-generation modules remain test dependencies of this
 * module for this suite to catch such a change.
 */
@DisplayName("`CoreJvmCompilerPlugins` should")
internal class CoreJvmCompilerPluginsSpec {

    @Test
    fun `name the plugin classes`() {
        CoreJvmCompilerPlugins.API_ANNOTATIONS shouldBe ApiAnnotationsPlugin::class.java.name
        CoreJvmCompilerPlugins.ENTITY shouldBe EntityPlugin::class.java.name
        CoreJvmCompilerPlugins.SIGNAL shouldBe SignalPlugin::class.java.name
        CoreJvmCompilerPlugins.REJECTION_THROWABLE shouldBe RThrowablePlugin::class.java.name
        CoreJvmCompilerPlugins.MARKER shouldBe MarkerPlugin::class.java.name
        CoreJvmCompilerPlugins.MESSAGE_GROUP shouldBe MessageGroupPlugin::class.java.name
        CoreJvmCompilerPlugins.UUID shouldBe UuidPlugin::class.java.name
        CoreJvmCompilerPlugins.COMPARABLE shouldBe ComparablePlugin::class.java.name
        CoreJvmCompilerPlugins.APP_QUERY shouldBe AppQueryPlugin::class.java.name
    }

    @Test
    fun `match the settings IDs of the plugins`() {
        CoreJvmCompilerPlugins.API_ANNOTATIONS shouldBe ApiAnnotationsPlugin.SETTINGS_ID
        CoreJvmCompilerPlugins.ENTITY shouldBe EntityPlugin.SETTINGS_ID
        CoreJvmCompilerPlugins.SIGNAL shouldBe SignalPlugin.SETTINGS_ID
        CoreJvmCompilerPlugins.MESSAGE_GROUP shouldBe MessageGroupPlugin.SETTINGS_ID
        CoreJvmCompilerPlugins.UUID shouldBe UuidPlugin.SETTINGS_ID
        CoreJvmCompilerPlugins.COMPARABLE shouldBe ComparablePlugin.SETTINGS_ID
        CoreJvmCompilerPlugins.APP_QUERY shouldBe AppQueryPlugin.SETTINGS_ID
    }
}
