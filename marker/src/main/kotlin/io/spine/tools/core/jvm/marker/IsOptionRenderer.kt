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

package io.spine.tools.core.jvm.marker

import io.spine.option.IsOption
import io.spine.tools.compiler.ast.MessageType
import io.spine.tools.compiler.ast.find
import io.spine.tools.compiler.ast.qualifiedName
import io.spine.tools.compiler.context.findHeader
import io.spine.tools.compiler.jvm.qualifiedJavaType
import io.spine.tools.compiler.jvm.render.superInterface
import io.spine.tools.psi.java.execute

/**
 * Makes message classes implement an interface specified in the option `(is).java_type`.
 *
 * @see EveryIsOptionRenderer
 */
internal class IsOptionRenderer : MarkerRenderer<MessagesWithIs>() {

    override fun doRender(view: MessagesWithIs) {
        view.typeList.forEach {
            doRender(it)
        }
    }

    private fun doRender(type: MessageType) {
        val isOption = type.optionList.find<IsOption>()
        check(isOption != null) {
            "Unable to find `(is)` option for the type `${type.name.qualifiedName}`."
        }
        val header = findHeader(type.file)!!
        val interfaceName = isOption.qualifiedJavaType(header)
        val interfaceProto = superInterface {
            name = interfaceName
        }

        execute {
            type.implementInterface(interfaceProto)
        }
    }
}
