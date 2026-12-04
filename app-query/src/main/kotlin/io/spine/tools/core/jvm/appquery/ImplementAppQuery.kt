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

import com.google.protobuf.Empty
import io.spine.tools.code.Java
import io.spine.tools.compiler.ast.MessageType
import io.spine.tools.compiler.ast.copy
import io.spine.tools.compiler.context.CodegenContext
import io.spine.tools.compiler.jvm.javaClassName
import io.spine.tools.compiler.jvm.render.DirectMessageAction
import io.spine.tools.compiler.jvm.render.ImplementInterface
import io.spine.tools.compiler.jvm.render.superInterface
import io.spine.tools.compiler.render.SourceFile
import io.spine.tools.core.jvm.appquery.AppQueryPlugin.Companion.RESPONSE

/**
 * Makes the Java class of the `Query` message of an Application Query implement
 * [AppQueryMessage][io.spine.base.AppQueryMessage] parameterized with the class of
 * the `Response` message declared next to the `Query`.
 *
 * ## API Note
 *
 * The class is public because its fully qualified name is used as a default
 * value in [AppQuerySettings][io.spine.tools.core.jvm.gradle.settings.AppQuerySettings].
 *
 * ## Implementation note
 *
 * The class descends from [DirectMessageAction] and delegates to [ImplementInterface] in
 * the [doRender] method instead of extending [ImplementInterface] directly.
 * The name of the `Response` class, passed as the generic argument of `AppQueryMessage`,
 * is resolved via [typeSystem], which is not yet initialized when the constructor is called.
 *
 * The interface is named by a string rather than by a class reference.
 * The Compiler runs this action with the Base classes it bundles, which may predate
 * `AppQueryMessage`. Only the generated code needs the interface.
 *
 * @param type The type of the `Query` message.
 * @param file The source code to which the action is applied.
 * @param context The code generation context in which this action runs.
 */
public class ImplementAppQuery(
    type: MessageType,
    file: SourceFile<Java>,
    context: CodegenContext
) : DirectMessageAction<Empty>(
    type = type,
    file = file,
    parameter = Empty.getDefaultInstance(),
    context = context
) {

    override fun doRender() {
        val response = type.name.copy { simpleName = RESPONSE }
        val responseClass = response.javaClassName(typeSystem)
        val action = ImplementInterface(
            type = type,
            file = file,
            superInterface = superInterface {
                name = APP_QUERY_MESSAGE
                genericArgument.add(responseClass.canonical)
            },
            context = context
        )
        action.render()
    }

    private companion object {

        /**
         * The canonical name of [AppQueryMessage][io.spine.base.AppQueryMessage].
         */
        private const val APP_QUERY_MESSAGE: String = "io.spine.base.AppQueryMessage"
    }
}
