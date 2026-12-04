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

import com.google.protobuf.Descriptors.Descriptor
import com.google.protobuf.Descriptors.GenericDescriptor
import io.kotest.matchers.string.shouldContain
import io.spine.tools.compiler.Compilation
import io.spine.tools.core.jvm.PluginTestSetup
import io.spine.tools.core.jvm.appquery.given.BoardStats
import io.spine.tools.core.jvm.appquery.given.DefaultSingleFileQueriesProto
import io.spine.tools.core.jvm.appquery.given.QueryWithoutResponse
import io.spine.tools.core.jvm.appquery.given.ResponseWithoutQuery
import io.spine.tools.core.jvm.appquery.given.SingleFileQueriesProto
import io.spine.tools.core.jvm.placeOf
import io.spine.tools.core.jvm.settings.AppQueries
import java.nio.file.Path

/**
 * Abstract base for suites testing [AppQueryPlugin].
 */
internal abstract class AppQueryPluginTestSetup : PluginTestSetup<AppQueries>(
    AppQueryPlugin(),
    AppQueryPlugin.SETTINGS_ID
) {

    /**
     * Creates the settings which the CoreJvm Compiler Gradle Plugin passes to
     * [AppQueryPlugin] by default.
     */
    override fun createSettings(projectDir: Path): AppQueries =
        createCompilerSettings(projectDir).toProto().appQueries

    /**
     * Excludes the compile-fail fixtures from regular pipeline runs.
     *
     * The files of [SingleFileQueriesProto] and [DefaultSingleFileQueriesProto] do not set
     * the `java_multiple_files` option to `true`: they set it to `false`, and do not set it,
     * respectively. They are tested in `SingleFileQueriesErrorSpec` and
     * `DefaultSingleFileQueriesErrorSpec`.
     *
     * [QueryWithoutResponse] and [ResponseWithoutQuery] nest only one message of the pair.
     * They are tested in `QueryWithoutResponseErrorSpec` and `ResponseWithoutQueryErrorSpec`.
     *
     * [BoardStats] is an entity state which declares an Application Query.
     * It is tested in `EntityStateAppQueryErrorSpec`.
     */
    override fun defaultExclusions(): List<GenericDescriptor> =
        listOf(
            SingleFileQueriesProto.getDescriptor(),
            DefaultSingleFileQueriesProto.getDescriptor(),
            QueryWithoutResponse.getDescriptor(),
            ResponseWithoutQuery.getDescriptor(),
            BoardStats.getDescriptor(),
        )
}

/**
 * Asserts that this error tells that a file of Application Queries does not set
 * the `java_multiple_files` option to `true`, refers to the given [place],
 * and gives the given [fix].
 *
 * @param place The place in the file in the format of [placeOf].
 * @param fix The sentence telling how to fix the file.
 */
internal fun Compilation.Error.shouldReportSingleFile(place: String, fix: String) {
    message.let {
        it shouldContain place
        it shouldContain "The file matches the file patterns of Application Queries"
        it shouldContain "does not set the `java_multiple_files` option to `true`"
        it shouldContain fix
    }
}

/**
 * The fix suggested for a file of Application Queries which sets
 * the `java_multiple_files` option to `false`.
 */
internal const val CHANGE_MULTIPLE_FILES: String =
    "Please change the value of the `java_multiple_files` option to `true`."

/**
 * The fix suggested for a file of Application Queries which does not set
 * the `java_multiple_files` option.
 */
internal const val ADD_MULTIPLE_FILES: String =
    "Please add `option java_multiple_files = true;` to the file."

/**
 * Asserts that this error tells that the given [type] nests the [present] message,
 * but not the [missing] one, and that it refers to the declaration of the [type].
 */
internal fun Compilation.Error.shouldReportHalfPair(
    type: Descriptor,
    present: String,
    missing: String
) {
    message.let {
        it shouldContain type.placeOf("message ${type.name} {")
        it shouldContain "The message `${type.fullName}` nests the `$present` message," +
                " but not `$missing`."
        it shouldContain "Please add the `$missing` message to `${type.name}`"
    }
}
