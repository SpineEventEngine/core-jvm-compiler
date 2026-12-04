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
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.maps.shouldContainKey
import io.kotest.matchers.shouldBe
import io.spine.base.MessageFile
import io.spine.tools.compiler.ast.FilePatternFactory
import io.spine.tools.compiler.jvm.render.ImplementInterface
import io.spine.tools.compiler.jvm.render.SuperInterface
import io.spine.tools.core.jvm.gradle.settings.AppQuerySettings.Companion.IMPLEMENT_APP_QUERY
import io.spine.tools.core.jvm.gradle.given.newProject
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`AppQuerySettings` should")
internal class AppQuerySettingsSpec {

    private lateinit var settings: AppQuerySettings

    @BeforeEach
    fun createSettings() {
        settings = AppQuerySettings(newProject())
    }

    @Test
    fun `be enabled by default`() {
        settings.enabled.get().shouldBeTrue()
    }

    @Test
    fun `select the files with names ending with 'queries_proto' by default`() {
        settings.patterns() shouldBe setOf(QUERIES_FILE)
    }

    @Test
    fun `implement 'AppQueryMessage' by default`() {
        settings.actions().actionMap.keys shouldBe AppQuerySettings.DEFAULT_ACTIONS.keys
        settings.actions().actionMap shouldContainKey IMPLEMENT_APP_QUERY
    }

    @Test
    fun `use the given file patterns instead of the default one`() {
        val regex = FilePatternFactory.regex(".*/app_queries/.*")
        val suffix = FilePatternFactory.suffix("reports.proto")
        settings.includeFiles(regex)
        settings.includeFiles(suffix)
        settings.patterns() shouldBe setOf(regex, suffix)
    }

    @Test
    fun `mark 'Query' messages with a custom interface`() {
        val iface = "com.acme.BoardQuery"
        settings.markAs(iface)
        val actions = settings.actions().actionMap
        actions.keys shouldBe setOf(IMPLEMENT_APP_QUERY, ImplementInterface::class.java.name)
        val superInterface = actions.getValue(ImplementInterface::class.java.name)
            .unpack(SuperInterface::class.java)
        superInterface.name shouldBe iface
    }

    @Test
    fun `convert itself to Protobuf`() {
        val proto = settings.toProto()
        proto.patternList shouldContainExactly listOf(QUERIES_FILE)
        proto.actions.actionMap shouldContainKey IMPLEMENT_APP_QUERY
    }

    private companion object {
        val QUERIES_FILE = FilePatternFactory.suffix(MessageFile.QUERIES.suffix())
    }
}
