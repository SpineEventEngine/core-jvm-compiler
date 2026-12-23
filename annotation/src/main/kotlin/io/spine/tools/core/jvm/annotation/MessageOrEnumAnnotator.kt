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
import io.spine.tools.compiler.ast.ProtoFileHeader
import io.spine.tools.compiler.jvm.MessageOrEnumConvention
import io.spine.tools.compiler.jvm.javaMultipleFiles
import io.spine.tools.core.annotation.ApiOption
import io.spine.tools.core.annotation.WithOptions
import io.spine.tools.core.annotation.isTrue

/**
 * An abstract base for annotators of message types and enums.
 *
 * This class defines the [convention] for the message types and enums.
 * It also implements filtering logic common for messages and enums in
 * [needsAnnotation] and [suitableFor] methods.
 */
internal sealed class MessageOrEnumAnnotator<T>(viewClass: Class<T>) :
    TypeAnnotator<T>(viewClass) where T : EntityState<*>, T : WithOptions {

    protected val convention by lazy {
        MessageOrEnumConvention(typeSystem)
    }

    override fun needsAnnotation(apiOption: ApiOption, header: ProtoFileHeader): Boolean {
        val singleFile = !header.javaMultipleFiles()
        // Compiler-produced options carry extra fields such as the option field
        // number, so match by the name and the value instead of comparing
        // whole `Option` instances.
        val fileOption = apiOption.fileOption
        val alreadyInHeader = header.optionList.any {
            it.name == fileOption.name && it.value.isTrue()
        }
        return !(singleFile && alreadyInHeader)
    }
}
