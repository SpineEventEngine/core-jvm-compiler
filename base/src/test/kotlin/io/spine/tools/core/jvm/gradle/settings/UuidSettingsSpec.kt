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

import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.maps.shouldContainKey
import io.spine.tools.compiler.jvm.render.ImplementInterface
import io.spine.tools.core.jvm.gradle.given.newProject
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`UuidSettings` should")
internal class UuidSettingsSpec {

    @Test
    fun `apply default actions`() {
        val settings = UuidSettings(newProject())
        settings.enabled.get().shouldBeTrue()

        val proto = settings.toProto()
        val actions = proto.actions.actionMap
        actions shouldContainKey ImplementInterface::class.java.name
        actions shouldContainKey "io.spine.tools.core.jvm.uuid.AddFactoryMethods"
    }
}
