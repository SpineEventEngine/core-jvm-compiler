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

package io.spine.tools.core.jvm.entity

import com.google.protobuf.Descriptors.Descriptor
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.spine.logging.testing.tapConsole
import io.spine.tools.core.jvm.entity.given.visibility.DefaultVisibility
import io.spine.tools.core.jvm.entity.given.visibility.DeprecatedVisibilityInternalAllProto
import io.spine.tools.core.jvm.entity.given.visibility.DeprecatedVisibilityProto
import io.spine.tools.core.jvm.entity.given.visibility.FullVisibilityInInternalFile
import io.spine.tools.core.jvm.entity.given.visibility.FullVisibilityOfInternalType
import io.spine.tools.core.jvm.entity.given.visibility.FullVisibilityViaField
import io.spine.tools.core.jvm.entity.given.visibility.NoneVisibility
import io.spine.tools.core.jvm.entity.given.visibility.NoneVisibilityInInternalFile
import io.spine.tools.core.jvm.entity.given.visibility.NoneVisibilityOfPublicType
import io.spine.tools.core.jvm.entity.given.visibility.QueryVisibility
import io.spine.tools.core.jvm.entity.given.visibility.QueryVisibilityOfPublicType
import io.spine.tools.core.jvm.entity.given.visibility.SubscribeVisibility
import io.spine.tools.core.jvm.entity.given.visibility.SubscribeVisibilityInInternalFile
import io.spine.tools.core.jvm.entity.given.visibility.SubscribeVisibilityOfInternalType
import io.spine.tools.core.jvm.placeOf
import java.nio.file.Path
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

@DisplayName("`EntityDiscovery` should")
internal class DeprecatedVisibilitySpec {

    companion object : EntityPluginTestSetup() {

        /**
         * The console output of the pipeline run over the fixture files.
         */
        private lateinit var output: String

        /**
         * The full names of the files declaring the entity states under the test.
         */
        private val fixtureFiles = listOf(
            DeprecatedVisibilityProto.getDescriptor(),
            DeprecatedVisibilityInternalAllProto.getDescriptor()
        ).map { it.fullName }

        @BeforeAll
        @JvmStatic
        fun setup(@TempDir projectDir: Path) {
            output = tapConsole {
                runPipeline(projectDir) { it.file.fullName in fixtureFiles }
            }
        }

        /**
         * Obtains the only warning printed for the given entity [state].
         */
        private fun warningFor(state: Descriptor): String {
            val warnings = output.lines().filter {
                it.startsWith("w: ") && "`${state.fullName}`" in it
            }
            warnings shouldHaveSize 1
            return warnings.first()
        }
    }

    @Test
    fun `say that the option is deprecated in favour of 'internal_type' and 'internal_all'`() {
        listOf(
            NoneVisibility.getDescriptor(),
            SubscribeVisibility.getDescriptor(),
            QueryVisibility.getDescriptor(),
            FullVisibilityViaField.getDescriptor(),
            FullVisibilityOfInternalType.getDescriptor(),
            SubscribeVisibilityOfInternalType.getDescriptor(),
            QueryVisibilityOfPublicType.getDescriptor(),
            NoneVisibilityInInternalFile.getDescriptor(),
            FullVisibilityInInternalFile.getDescriptor(),
            SubscribeVisibilityInInternalFile.getDescriptor(),
            NoneVisibilityOfPublicType.getDescriptor(),
        ).forEach {
            warningFor(it).let { warning ->
                warning shouldContain "The `(entity).visibility` option is deprecated"
                warning shouldContain
                        "use the `(internal_type)` or `(internal_all)` option instead"
            }
        }
    }

    @Test
    fun `suggest '(internal_type) = true' instead of 'NONE'`() {
        val state = NoneVisibility.getDescriptor()
        val option = "option (entity) = { kind: AGGREGATE visibility: NONE };"
        warningFor(state).let {
            it shouldContain state.placeOf(option)
            it shouldContain "sets the `(entity).visibility` option to `NONE`"
            it shouldContain "add `option (internal_type) = true;`"
        }
    }

    @Test
    fun `suggest removing 'SUBSCRIBE' and tell that the state can also be queried`() {
        warningFor(SubscribeVisibility.getDescriptor()).let {
            it shouldContain "sets the `(entity).visibility` option to `SUBSCRIBE`"
            it shouldContain "without it, the message stays available outside" +
                    " its Bounded Context"
            it shouldContain "can be both subscribed to and queried"
        }
    }

    @Test
    fun `suggest removing 'QUERY' and tell that the state can also be subscribed to`() {
        warningFor(QueryVisibility.getDescriptor()).let {
            it shouldContain "sets the `(entity).visibility` option to `QUERY`"
            it shouldContain "without it, the message stays available outside" +
                    " its Bounded Context"
            it shouldContain "can be both subscribed to and queried"
        }
    }

    @Test
    fun `suggest removing 'FULL' and refer to the message if the option has no location`() {
        val state = FullVisibilityViaField.getDescriptor()
        warningFor(state).let {
            it shouldContain state.placeOf("message ${state.name} {")
            it shouldContain "sets the `(entity).visibility` option to `FULL`"
            it shouldContain "without it, the message stays available outside" +
                    " its Bounded Context"
            it shouldNotContain "subscribed to and queried"
        }
    }

    @Test
    fun `tell that the visibility has no effect if the message sets 'internal_type'`() {
        listOf(
            FullVisibilityOfInternalType.getDescriptor(),
            SubscribeVisibilityOfInternalType.getDescriptor(),
            NoneVisibilityOfPublicType.getDescriptor(),
        ).forEach {
            warningFor(it).let { warning ->
                warning shouldContain "remove `visibility` from the `(entity)` option:" +
                        " it has no effect because the message sets the `(internal_type)` option"
                warning shouldNotContain "add `option (internal_type)"
                warning shouldNotContain "subscribed to and queried"
            }
        }
    }

    @Test
    fun `tell that a state made public by '(internal_type)' can be subscribed to and queried`() {
        warningFor(QueryVisibilityOfPublicType.getDescriptor()).let {
            it shouldContain "sets the `(entity).visibility` option to `QUERY`"
            it shouldContain "remove `visibility` from the `(entity)` option:" +
                    " it has no effect because the message sets the `(internal_type)` option"
            it shouldContain "can be both subscribed to and queried"
        }
    }

    @Test
    fun `tell that 'NONE' is redundant in a file with '(internal_all) = true'`() {
        warningFor(NoneVisibilityInInternalFile.getDescriptor()).let {
            it shouldContain "the `(internal_all)` option of the file already makes" +
                    " the message internal"
            it shouldNotContain "add `option (internal_type)"
        }
    }

    @Test
    fun `suggest '(internal_type) = false' instead of 'FULL' in a file with 'internal_all'`() {
        warningFor(FullVisibilityInInternalFile.getDescriptor()).let {
            it shouldContain "add `option (internal_type) = false;`"
            it shouldContain "despite the `(internal_all)` option of the file"
        }
    }

    @Test
    fun `suggest '(internal_type) = false' instead of 'SUBSCRIBE' in a file with 'internal_all'`() {
        warningFor(SubscribeVisibilityInInternalFile.getDescriptor()).let {
            it shouldContain "add `option (internal_type) = false;`"
            it shouldContain "can be both subscribed to and queried"
        }
    }

    @Test
    fun `not warn about the 'DEFAULT' visibility`() {
        output shouldNotContain "`${DefaultVisibility.getDescriptor().fullName}`"
    }
}
