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

package io.spine.tools.core.annotation

import io.spine.tools.compiler.plugin.Plugin
import io.spine.server.BoundedContextBuilder
import io.spine.tools.core.jvm.annotation.ClassPatternAnnotator
import io.spine.tools.core.jvm.annotation.EnumAnnotator
import io.spine.tools.core.jvm.annotation.FieldAnnotator
import io.spine.tools.core.jvm.annotation.MessageAnnotator
import io.spine.tools.core.jvm.annotation.MethodPatternAnnotator
import io.spine.tools.core.jvm.annotation.OuterClassAnnotationDiscovery
import io.spine.tools.core.jvm.annotation.OuterClassAnnotator
import io.spine.tools.core.jvm.annotation.ServiceAnnotationRenderer

/**
 * A Spine Compiler plugin that annotates Java code with API level annotations that match
 * the API level options defined in Protobuf files.
 *
 * Spine SDK defines two ways for defining API level stability for the Java code:
 *
 * 1. **API level annotations for Java classes** such as
 * [Beta][io.spine.annotation.Beta] or [Internal][io.spine.annotation.Internal].
 * These annotations are used for the handcrafted code.
 * Please see `io.spine.annotation` package for details.
 *
 * 2. **API level options for Protobuf types.** These options are used
 * defined in the `options.proto` file, which is likely to be imported by most of
 * the Protobuf files of a Spine-based application.
 * These options result in annotations in the generated code.
 *
 * The file `options.proto` defines options for files, message types, fields, and services that
 * serve the same purpose as the API level annotations for Java classes.
 *
 * This plugin annotates the Java code produced by the Protobuf compiler, taking into account
 * options discovered in corresponding definitions.
 *
 * @see ApiOption
 */
public class ApiAnnotationsPlugin : Plugin(
    renderers = listOf(
        MessageAnnotator(),
        EnumAnnotator(),
        ServiceAnnotationRenderer(),
        OuterClassAnnotator(),
        FieldAnnotator(),
        ClassPatternAnnotator(),
        MethodPatternAnnotator()
    ),
    views = setOf(
        EnumAnnotationsView::class.java,
        MessageAnnotationsView::class.java,
        MessageFieldAnnotationsView::class.java,
        ServiceAnnotationsView::class.java,
    )
) {
    override fun extend(context: BoundedContextBuilder) {
        context.add(FileOptionsProcess::class.java)
        context.add(OuterClassAnnotationDiscovery.Repository())
    }

    public companion object {

        /**
         * The ID for obtaining settings of the plugin.
         */
        public val SETTINGS_ID: String = ApiAnnotationsPlugin::class.java.canonicalName
    }
}
