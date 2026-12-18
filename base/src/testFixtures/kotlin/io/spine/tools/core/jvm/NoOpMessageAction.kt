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

package io.spine.tools.core.jvm

import com.google.protobuf.Empty
import io.spine.tools.compiler.ast.MessageType
import io.spine.tools.compiler.context.CodegenContext
import io.spine.tools.compiler.render.MessageAction
import io.spine.tools.compiler.render.SourceFile
import io.spine.tools.code.Java

/**
 * A test fixture action that does nothing.
 */
class NoOpMessageAction(
    type: MessageType,
    file: SourceFile<Java>,
    context: CodegenContext
) : MessageAction<Java, Empty>(Java, type, file, Empty.getDefaultInstance(), context) {

    override fun render() {
        // Do nothing.
    }
}
