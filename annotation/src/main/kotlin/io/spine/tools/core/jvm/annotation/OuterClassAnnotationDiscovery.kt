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

import io.spine.tools.compiler.ast.File
import io.spine.tools.compiler.ast.event.FileEntered
import io.spine.tools.compiler.jvm.javaMultipleFiles
import io.spine.server.event.NoReaction
import io.spine.server.event.React
import io.spine.server.procman.ProcessManager
import io.spine.server.procman.ProcessManagerRepository
import io.spine.server.route.EventRouting
import io.spine.tools.core.annotation.ApiOption.Companion.findMatching
import io.spine.tools.core.annotation.isTrue

/**
 * A process manager that discovers the API annotation options set on the outer
 * class of a Protobuf file that has `java_multiple_files` set to `false`.
 *
 * @see OuterClassAnnotator
 */
internal class OuterClassAnnotationDiscovery:
    ProcessManager<File, OuterClassAnnotations, OuterClassAnnotations.Builder>() {

    @React
    fun on(e: FileEntered): NoReaction {
        // The check here is a safety net. We should get only events for proto
        // files with `java_multiple_files` set to `false`, for which a single
        // outer class is generated. See `Repository.setupEventRouting`.
        if (!e.header.javaMultipleFiles()) {
            alter {
                file = e.file
                header = e.header
                e.header.optionList
                    .filter { it.value.isTrue() }
                    .mapNotNull { findMatching(it) }
                    .forEach {
                        // We care here only about the message options because service options
                        // are handled by `ServiceAnnotationsView`, and gRPC services are top
                        // level classes anyway. Using the message option would trigger
                        // the annotation that would have been added to a message class if it
                        // were a top level.
                        addOption(it.messageOption)
                    }
            }
        }
        return noReaction()
    }

    class Repository :
        ProcessManagerRepository<File, OuterClassAnnotationDiscovery, OuterClassAnnotations>() {

        override fun setupEventRouting(routing: EventRouting<File>) {
            super.setupEventRouting(routing)
            routing.route<FileEntered> { e, _ ->
                // If the proto file assumes multiple files, there's no need to
                // look for outer class options.
                if (e.header.javaMultipleFiles()) {
                    emptySet<File>()
                } else {
                    setOf(e.file)
                }
            }
        }
    }
}
