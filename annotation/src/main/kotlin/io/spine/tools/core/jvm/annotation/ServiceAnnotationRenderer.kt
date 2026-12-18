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
import io.spine.tools.compiler.jvm.GrpcServiceConvention
import io.spine.tools.compiler.jvm.file.hasGrpcRoot
import io.spine.tools.compiler.render.SourceFileSet
import io.spine.tools.core.annotation.ApiOption
import io.spine.tools.core.annotation.ServiceAnnotations

/**
 * Annotates Java implementations of gRPC services.
 *
 * @see io.spine.tools.core.annotation.ServiceAnnotationsView
 */
internal class ServiceAnnotationRenderer :
    TypeAnnotator<ServiceAnnotations>(ServiceAnnotations::class.java) {

    private val convention by lazy {
        GrpcServiceConvention(typeSystem)
    }

    override fun annotateType(view: ServiceAnnotations, annotationClass: Class<out Annotation>) {
        val serviceClass = convention.declarationFor(view.service).name
        val annotation = ApiAnnotation(serviceClass, annotationClass)
        annotation.registerWith(context)
        annotation.renderSources(sources)
    }

    override fun suitableFor(sources: SourceFileSet): Boolean =
        sources.hasGrpcRoot

    /**
     * Always returns `true` because gRPC services are top-level classes and
     * as such are always annotated.
     */
    override fun needsAnnotation(apiOption: ApiOption, header: ProtoFileHeader): Boolean = true
}
