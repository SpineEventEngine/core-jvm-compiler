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

@file:Suppress("UNUSED_PARAMETER")

package io.spine.tools.core.annotation

import io.spine.tools.compiler.ast.File
import io.spine.tools.compiler.ast.Option
import io.spine.tools.compiler.ast.ProtobufSourceFile
import io.spine.tools.compiler.ast.event.FileExited
import io.spine.tools.compiler.ast.event.FileOptionDiscovered
import io.spine.server.event.NoReaction
import io.spine.server.event.React
import io.spine.server.procman.ProcessManager
import io.spine.server.query.select
import io.spine.tools.core.annotation.ApiOption.Companion.findMatching
import io.spine.tools.core.annotation.event.FileOptionMatched
import io.spine.tools.core.annotation.event.fileOptionMatched

/**
 * Transforms options defined in a Protobuf file into [FileOptionMatched] events that match
 * a file-level option with an option for a corresponding Protobuf type such as
 * a message, an enum, or a service defined in the file.
 *
 * @see io.spine.tools.core.annotation.event.FileOptionMatched
 */
internal class FileOptionsProcess : ProcessManager<File, FileOptions, FileOptions.Builder>() {

    @React
    fun on(e: FileOptionDiscovered): NoReaction {
        val isApiLevelOption = findMatching(e.option) != null
        val optionValue = e.option.value
        if (isApiLevelOption && optionValue.isTrue()) {
            alter {
                file = e.file
                addOption(e.option)
            }
        }
        return noReaction()
    }

    @React
    fun on(e: FileExited): Iterable<FileOptionMatched> {
        if (state.optionList.isEmpty()) {
            // There are no API-related options in this file.
            return emptyList()
        }
        return emitEvents()
    }

    private fun emitEvents(): Iterable<FileOptionMatched> {
        val currentFile = state.file
        val protoSrc = select<ProtobufSourceFile>().findById(currentFile)
        check(protoSrc != null) {
            "Unable to load type data of the Protobuf source file with path `$currentFile`."
        }
        val events = mutableListOf<FileOptionMatched>()

        state.optionList.forEach { fileOption ->
            val apiOption = findMatching(fileOption)
            apiOption?.let {
                protoSrc.addEvents(events, fileOption, it)
            }
        }
        return events
    }
}

private fun ProtobufSourceFile.addEvents(
    events: MutableList<FileOptionMatched>,
    fileOption: Option,
    apiOption: ApiOption
) {
    addMessageEvents(events, fileOption, apiOption.messageOption)
    addEnumEvents(events, fileOption, apiOption.messageOption)
    apiOption.serviceOption?.let { serviceOption ->
        addServiceEvents(events, fileOption, serviceOption)
    }
}

private fun ProtobufSourceFile.addMessageEvents(
    events: MutableList<FileOptionMatched>,
    fileOption: Option,
    typeOption: Option
) {
    val thisSource = this
    typeMap.values.forEach { message ->
        events.add(fileOptionMatched {
            file = thisSource.file
            this.fileOption = fileOption
            this@fileOptionMatched.messageType = message.name
            assumed = typeOption
        })
    }
}

private fun ProtobufSourceFile.addEnumEvents(
    events: MutableList<FileOptionMatched>,
    fileOption: Option,
    typeOption: Option
) {
    val thisSource = this
    enumTypeMap.values.forEach { enumType ->
        events.add(fileOptionMatched {
            file = thisSource.file
            this.fileOption = fileOption
            this@fileOptionMatched.enumType = enumType.name
            assumed = typeOption
        })
    }
}

private fun ProtobufSourceFile.addServiceEvents(
    events: MutableList<FileOptionMatched>,
    fileOption: Option,
    serviceOption: Option
) {
    val thisSource = this
    serviceMap.values.forEach {
        events.add(fileOptionMatched {
            file = thisSource.file
            this.fileOption = fileOption
            service = it.name
            assumed = serviceOption
        })
    }
}
