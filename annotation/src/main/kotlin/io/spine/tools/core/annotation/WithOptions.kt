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

import io.spine.annotation.GeneratedMixin
import io.spine.tools.compiler.ast.File
import io.spine.tools.compiler.ast.Option

/**
 * Common interface for views that deal with API options.
 */
@GeneratedMixin
public interface WithOptions {

    /**
     * Obtains a list of options in a corresponding Protobuf code element
     * such as a file, a message, an enum, or a service.
     */
    public fun getOptionList(): List<Option>

    /**
     * Obtains the file to which this element belongs.
     */
    public fun getFile(): File
}

/**
 * Shortcut for [WithOptions.getOptionList].
 */
@get:JvmName("optionList")
public val WithOptions.optionList: List<Option>
    get() = getOptionList()

/**
 * Shortcut for [WithOptions.getFile].
 */
@get:JvmName("file")
public val WithOptions.file: File
    get() = getFile()
