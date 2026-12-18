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

package io.spine.tools.core.jvm.entity.query

import com.google.protobuf.Empty
import io.spine.tools.compiler.ast.MessageType
import io.spine.tools.compiler.context.CodegenContext
import io.spine.tools.compiler.jvm.render.DirectMessageAction
import io.spine.tools.compiler.render.SourceFile
import io.spine.tools.compiler.settings.loadSettings
import io.spine.tools.code.Java
import io.spine.tools.core.jvm.entity.EntityPluginComponent
import io.spine.tools.core.jvm.settings.Entities
import io.spine.tools.psi.java.execute

/**
 * Extends the code of an entity state type for supporting queries.
 *
 * In particular:
 *  * Adds a nested class called [QueryBuilder][QueryBuilderClass].
 *  * Adds a nested class called [Query][QueryClass].
 *  * Adds the method called [query][QueryMethod] under the entity state class.
 */
public class AddQuerySupport(
    type: MessageType,
    file: SourceFile<Java>,
    context: CodegenContext
) : DirectMessageAction<Empty>(type, file, Empty.getDefaultInstance(), context),
    EntityPluginComponent {

    private val settings: Entities by lazy {
        loadSettings()
    }

    override fun doRender() {
        execute {
            // The `query()` method is added after constructors.
            QueryMethod(file).run {
                render()
            }
            // The `QueryBuilder` class is added at the bottom, before the `Query` class.
            QueryBuilderClass(type, file, settings, context).run {
                render()
            }
            // The `Query` class comes last.
            QueryClass(type, file, settings, context).run {
                render()
            }
        }
    }
}
