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

import io.spine.server.event.NoReaction
import io.spine.server.event.React
import io.spine.server.event.asA
import io.spine.server.tuple.EitherOf2
import io.spine.tools.compiler.Compilation
import io.spine.tools.compiler.ast.MessageType
import io.spine.tools.compiler.ast.TypeName
import io.spine.tools.compiler.ast.event.TypeDiscovered
import io.spine.tools.compiler.ast.isTopLevel
import io.spine.tools.compiler.ast.matches
import io.spine.tools.compiler.ast.qualifiedName
import io.spine.tools.compiler.plugin.Reaction
import io.spine.tools.compiler.settings.loadSettings
import io.spine.tools.compiler.type.message
import io.spine.tools.core.jvm.appquery.AppQueryPlugin.Companion.QUERY
import io.spine.tools.core.jvm.appquery.AppQueryPlugin.Companion.RESPONSE
import io.spine.tools.core.jvm.appquery.event.AppQueryDiscovered
import io.spine.tools.core.jvm.appquery.event.appQueryDiscovered
import io.spine.tools.core.jvm.settings.AppQueries

/**
 * Reacts to the [TypeDiscovered] event and emits [AppQueryDiscovered] if the discovered
 * type declares an Application Query, or [NoReaction] otherwise.
 *
 * Only top-level messages declared in the files matching
 * the [file patterns][AppQueries.getPatternList] are considered.
 * Such a message declares an Application Query when it nests both the `Query` and
 * the `Response` messages. A message which nests neither is left as it is.
 *
 * The reaction reports a compilation error if the message nests only one of the two.
 *
 * @see AppQueries
 * @see AppQueryDiscovered
 */
internal class AppQueryDiscovery : Reaction<TypeDiscovered>(), AppQueryPluginComponent {

    /**
     * The settings passed by the CoreJvm Compiler to [AppQueryPlugin].
     */
    private val settings: AppQueries by lazy {
        loadSettings()
    }

    @React
    override fun whenever(event: TypeDiscovered): EitherOf2<AppQueryDiscovered, NoReaction> {
        val type = event.type
        if (!type.isTopLevel || settings.patternList.none { it.matches(type) }) {
            return ignore()
        }
        val queryName = type.nestedMessage(QUERY)
        val responseName = type.nestedMessage(RESPONSE)
        return when {
            queryName == null && responseName == null -> ignore()
            queryName == null -> reportHalfPair(type, present = RESPONSE, missing = QUERY)
            responseName == null -> reportHalfPair(type, present = QUERY, missing = RESPONSE)
            else -> appQueryDiscovered {
                file = event.file
                query = typeSystem.message(queryName)
            }.asA()
        }
    }
}

/**
 * Obtains the name of the message with the given [simpleName] nested directly in this type.
 *
 * @return the name of the nested message, or `null` if this type does not nest such a message.
 */
private fun MessageType.nestedMessage(simpleName: String): TypeName? =
    nestedMessagesList.find { it.simpleName == simpleName }

/**
 * Reports a compilation error telling that the given [type] nests the [present] message,
 * but not the [missing] one.
 *
 * The error refers to the declaration of the [type], which lacks the [missing] message.
 */
private fun reportHalfPair(type: MessageType, present: String, missing: String): Nothing =
    Compilation.error(type.file, type.span) {
        "The message `${type.qualifiedName}` nests the `$present` message, but not `$missing`." +
                " In a file of Application Queries, a top-level message which nests" +
                " `$QUERY` or `$RESPONSE` declares an Application Query and must nest both." +
                " Please add the `$missing` message to `${type.name.simpleName}`," +
                " or rename `$present`."
    }
