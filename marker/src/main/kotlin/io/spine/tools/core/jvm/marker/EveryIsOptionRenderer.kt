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

import com.google.protobuf.Message
import com.intellij.psi.PsiJavaFile
import io.spine.tools.compiler.jvm.ClassName
import io.spine.tools.compiler.jvm.qualifiedJavaType
import io.spine.tools.compiler.jvm.render.CreateInterface
import io.spine.tools.compiler.jvm.render.superInterface
import io.spine.tools.compiler.render.SourceFile
import io.spine.tools.code.Java
import io.spine.tools.core.jvm.GeneratedAnnotation
import io.spine.tools.java.reference
import io.spine.tools.psi.java.addFirst
import io.spine.tools.psi.java.execute
import io.spine.tools.psi.java.topLevelClass

/**
 * Makes message classes implement an interface specified by the option `(every_is).java_type`.
 *
 * If the value of `(every_is).generated` is set to `true`, the interface is generated.
 * Otherwise, the generated code assumes that the interface already exists.
 *
 * @see IsOptionRenderer
 */
internal class EveryIsOptionRenderer : MarkerRenderer<EveryIsMessages>() {

    override fun doRender(view: EveryIsMessages) {
        execute {
            view.run {
                val interfaceName = option.qualifiedJavaType(header)
                createInterface(interfaceName)
                implementInTypes(interfaceName)
            }
        }
    }

    /**
     * The super base interface for all generated interfaces.
     */
    private val superBase = superInterface {
        name = Message::class.java.reference
    }

    private fun EveryIsMessages.createInterface(name: InterfaceName) {
        if (option.generate) {
            val iface = ClassName.guess(name)
            val createdFile = CreateInterface(iface, superBase).render(sources)
            annotate(createdFile)
        }
    }

    private fun EveryIsMessages.implementInTypes(name: InterfaceName) {
        val interfaceProto = superInterface {
            this.name = name
        }
        typeList.forEach {
            it.implementInterface(interfaceProto)
        }
    }
}

private fun annotate(file: SourceFile<Java>) {
    val psiFile = file.psi() as PsiJavaFile
    val annotation = GeneratedAnnotation.forPsi()
    psiFile.topLevelClass.addFirst(annotation)
    val updatedCode = psiFile.text
    file.overwrite(updatedCode)
}
