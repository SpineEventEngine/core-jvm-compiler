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

package io.spine.tools.core.jvm.annotation

import io.spine.tools.compiler.ast.FieldName
import io.spine.tools.compiler.ast.MessageType
import io.spine.tools.compiler.jvm.MessageOrBuilderConvention
import io.spine.tools.compiler.jvm.MessageOrEnumConvention
import io.spine.tools.core.annotation.ApiOption
import io.spine.tools.core.annotation.FieldOptions
import io.spine.tools.core.annotation.MessageFieldAnnotations
import io.spine.tools.core.annotation.isTrue
import io.spine.tools.java.reference

/**
 * Annotates methods for accessing fields of a message class, the builder of the message, and
 * `MessageOrBuilder` interface.
 */
internal class FieldAnnotator :
    ProtoAnnotator<MessageFieldAnnotations>(MessageFieldAnnotations::class.java) {

    private val convention by lazy {
        MessageOrEnumConvention(typeSystem)
    }

    private val messageOrBuilderConvention by lazy {
        MessageOrBuilderConvention(typeSystem)
    }

    override fun annotate(view: MessageFieldAnnotations) {
        view.fieldOptionsList.forEach { fieldOption ->
            annotateField(view, fieldOption)
        }
    }

    private fun annotateField(
        view: MessageFieldAnnotations,
        fieldOption: FieldOptions
    ) {
        val messageType = typeSystem.findMessage(view.type)!!.first
        // Options with the `false` value do not produce annotations.
        val enabledOptions = fieldOption.optionList.filter { it.value.isTrue() }
        enabledOptions.forEach { option ->
            val apiOption = ApiOption.findMatching(option)
            check(apiOption != null) {
                "Unable to find an API option for `${option.name}`."
            }
            val annotationClass = annotationClass(apiOption)
            annotateAccessors(
                messageType,
                fieldOption.field,
                annotationClass
            )
        }
    }

    private fun annotateAccessors(
        messageType: MessageType,
        fieldName: FieldName,
        annotationClass: Class<out Annotation>
    ) {
        val messageDeclaration =
            convention.declarationFor(messageType.name)
        val messageOrBuilderDeclaration =
            messageOrBuilderConvention.declarationFor(messageType.name)

        val messageFile = sources.file(messageDeclaration.path)
        val messageClass = messageDeclaration.name

        val annotationLine = "@${annotationClass.reference}"

        val gettersInMessage = FieldAccessors(messageClass, fieldName)
        messageFile.at(gettersInMessage)
            .add(annotationLine)

        val builderClass = messageClass.nested("Builder")
        val builderAccessors = FieldAccessors(builderClass, fieldName)
        messageFile.at(builderAccessors)
            .add(annotationLine)

        val messageOrBuilderFile = sources.file(messageOrBuilderDeclaration.path)
        val messageOrBuilderClass = messageOrBuilderDeclaration.name
        val accessors = FieldAccessors(messageOrBuilderClass, fieldName)
        messageOrBuilderFile.at(accessors)
            .add(annotationLine)
    }
}
