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

import io.spine.tools.compiler.ast.ProtoFileHeader
import io.spine.tools.compiler.jvm.ClassName
import io.spine.tools.compiler.jvm.javaOuterClassName
import io.spine.tools.compiler.jvm.javaPackage
import io.spine.tools.core.annotation.ApiOption

/**
 * Annotates the outer class of a `.proto` file IFF `java_multiple_files` option is set to `true`.
 *
 * @see OuterClassAnnotationDiscovery
 */
internal class OuterClassAnnotator :
    TypeAnnotator<OuterClassAnnotations>(OuterClassAnnotations::class.java) {

    override fun annotateType(view: OuterClassAnnotations, annotationClass: Class<out Annotation>) {
        val outerClassName = view.header.javaOuterClassName()
        val packageName = view.header.javaPackage()
        val className = ClassName(packageName, outerClassName)
        ApiAnnotation(className, annotationClass).let {
            it.registerWith(context)
            it.renderSources(sources)
        }
    }

    /**
     * Always returns `true` assuming that if this renderer is invoked, the outer class
     * to be annotated was discovered by the [OuterClassAnnotationDiscovery] process.
     */
    override fun needsAnnotation(apiOption: ApiOption, header: ProtoFileHeader): Boolean = true
}
