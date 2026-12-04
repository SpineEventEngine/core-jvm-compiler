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

import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.maps.shouldContainKey
import io.spine.tools.core.jvm.gradle.settings.EntitySettings.Companion.IMPLEMENT_ENTITY_STATE
import io.spine.tools.core.jvm.gradle.given.newProject
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`EntitySettings` should")
internal class EntitySettingsSpec {

    private lateinit var settings: EntitySettings

    @BeforeEach
    fun createSettings() {
        settings = EntitySettings(newProject())
    }

    @Test
    fun `use the 'entity' option by default`() {
        settings.options.get() shouldContain "entity"
    }

    @Test
    fun `generate queries by default`() {
        settings.toProto().generateQueries.shouldBeTrue()
    }

    @Test
    fun `allow skipping query generation`() {
        settings.skipQueries()
        settings.toProto().generateQueries.shouldBeFalse()
    }

    @Test
    fun `allow re-enabling query generation`() {
        settings.skipQueries()
        settings.generateQueries()
        settings.toProto().generateQueries.shouldBeTrue()
    }

    @Test
    fun `convert itself to Protobuf`() {
        val proto = settings.toProto()
        proto.optionList.map { it.name } shouldContain "entity"
        proto.actions.actionMap shouldContainKey IMPLEMENT_ENTITY_STATE
    }
}
