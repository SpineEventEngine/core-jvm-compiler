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

import io.spine.tools.compiler.jvm.ClassName
import io.spine.tools.compiler.jvm.MessageOrBuilderConvention
import io.spine.tools.core.annotation.MessageAnnotations

/**
 * Annotates a message class and a `MessageOrBuilder` interface with the given annotation.
 *
 * @see io.spine.tools.core.annotation.MessageAnnotationsView
 */
internal class MessageAnnotator :
    MessageOrEnumAnnotator<MessageAnnotations>(MessageAnnotations::class.java) {

    private val messageOrBuilderConvention by lazy {
        MessageOrBuilderConvention(typeSystem)
    }

    override fun annotateType(view: MessageAnnotations, annotationClass: Class<out Annotation>) {
        val typeName = view.type
        val messageClass = convention.declarationFor(typeName).name
        val messageOrBuilderClass = messageOrBuilderConvention.declarationFor(typeName).name
        annotationClass.run {
            annotate(messageClass)
            annotate(messageOrBuilderClass)
        }
    }

    private fun Class<out Annotation>.annotate(cls: ClassName) {
        ApiAnnotation(cls, this).let {
            it.registerWith(context)
            it.doRender(sources)
        }
    }
}
