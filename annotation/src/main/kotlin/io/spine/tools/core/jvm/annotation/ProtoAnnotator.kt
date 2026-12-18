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

import io.spine.base.EntityState
import io.spine.tools.compiler.render.SourceFileSet

/**
 * An abstract base for annotation renderers that annotate Protobuf generated code
 * in accordance to API level options found in the source proto files.
 *
 * @param T the type of the view state that contains information about annotated types.
 */
internal abstract class ProtoAnnotator<T>(
    private val viewClass: Class<T>
) : Annotator() where T : EntityState<*> {

    /**
     * The sources passed for processing to this renderer.
     */
    protected lateinit var sources: SourceFileSet

    final override fun render(sources: SourceFileSet) {
        if (suitableFor(sources)) {
            this.sources = sources
            doRender()
        }
    }

    private fun doRender() {
        val annotated: Set<T> = select(viewClass).all()
        annotated.forEach {
            annotate(it)
        }
    }

    /**
     * Annotates the code according to the given view state.
     */
    protected abstract fun annotate(view: T)
}
