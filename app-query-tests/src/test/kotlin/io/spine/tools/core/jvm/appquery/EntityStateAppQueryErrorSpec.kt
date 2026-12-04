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

import io.kotest.matchers.string.shouldContain
import io.spine.testing.compiler.acceptingOnly
import io.spine.testing.compiler.assertCompilationError
import io.spine.tools.core.jvm.CompanionPlugin
import io.spine.tools.core.jvm.appquery.given.BoardStats
import io.spine.tools.core.jvm.entity.EntityPlugin
import io.spine.tools.core.jvm.entity.EntityPlugin.Companion.QUERY_CLASS_NAME
import io.spine.tools.core.jvm.placeOf
import java.nio.file.Path
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

/**
 * Tests that an entity state cannot declare an Application Query.
 *
 * [EntityPlugin] generates a class named `Query` under an entity state, and reserves
 * the name. So, the `Query` message of the Application Query clashes with the generated
 * class, and [EntityPlugin] reports the error. The suite runs [AppQueryPlugin] and
 * [EntityPlugin] in one pipeline, as the CoreJvm Compiler does.
 */
@DisplayName("`AppQueryPlugin` with `EntityPlugin` should")
internal class EntityStateAppQueryErrorSpec {

    companion object : AppQueryPluginTestSetup() {

        override fun companionPlugins(projectDir: Path): List<CompanionPlugin> {
            val entities = createCompilerSettings(projectDir).toProto().entities
            val entityPlugin = CompanionPlugin(
                plugin = EntityPlugin(),
                settingsId = EntityPlugin.SETTINGS_ID,
                settings = entities
            )
            return listOf(entityPlugin)
        }
    }

    @Test
    fun `reject an entity state which declares an Application Query`(
        @TempDir projectDir: Path
    ) {
        val state = BoardStats.getDescriptor()
        val query = BoardStats.Query.getDescriptor()
        val (error, _) = assertCompilationError {
            runPipeline(projectDir, acceptingOnly(state))
        }
        error.message.let {
            it shouldContain query.placeOf("message Query {")
            it shouldContain "The message `${query.fullName}`" +
                    " cannot have the name `$QUERY_CLASS_NAME`."
            it shouldContain "for the entity state `${state.fullName}`"
        }
    }
}
