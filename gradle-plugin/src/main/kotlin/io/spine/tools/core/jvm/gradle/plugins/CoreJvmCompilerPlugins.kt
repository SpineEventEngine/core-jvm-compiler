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

/**
 * The class names of the Compiler plugins provided by the modules of
 * the CoreJvm Compiler.
 *
 * The Compiler accepts plugin classes by name, and the settings ID of each
 * plugin equals its class name. Referring to the plugins by these constants —
 * rather than via class references — frees this module from compile-time
 * dependencies on the code-generation modules, whose classes run inside
 * the Compiler CLI classpath and not on the build classpath of consumer
 * projects.
 *
 * `CoreJvmCompilerPluginsSpec` verifies each constant against the class it
 * names, so a rename or a move of a plugin class fails the build of this
 * module instead of silently breaking the code generation of consumers.
 */
internal object CoreJvmCompilerPlugins {

    /** `ApiAnnotationsPlugin` of the `annotation` module. */
    const val API_ANNOTATIONS = "io.spine.tools.core.annotation.ApiAnnotationsPlugin"

    /** `EntityPlugin` of the `entity` module. */
    const val ENTITY = "io.spine.tools.core.jvm.entity.EntityPlugin"

    /** `SignalPlugin` of the `signal` module. */
    const val SIGNAL = "io.spine.tools.core.jvm.signal.SignalPlugin"

    /** `RThrowablePlugin` of the `signal` module. */
    const val REJECTION_THROWABLE = "io.spine.tools.core.jvm.signal.rejection.RThrowablePlugin"

    /** `MarkerPlugin` of the `marker` module. */
    const val MARKER = "io.spine.tools.core.jvm.marker.MarkerPlugin"

    /** `MessageGroupPlugin` of the `message-group` module. */
    const val MESSAGE_GROUP = "io.spine.tools.core.jvm.mgroup.MessageGroupPlugin"

    /** `UuidPlugin` of the `uuid` module. */
    const val UUID = "io.spine.tools.core.jvm.uuid.UuidPlugin"

    /** `ComparablePlugin` of the `comparable` module. */
    const val COMPARABLE = "io.spine.tools.core.jvm.comparable.ComparablePlugin"

    /** `AppQueryPlugin` of the `app-query` module. */
    const val APP_QUERY = "io.spine.tools.core.jvm.appquery.AppQueryPlugin"
}
