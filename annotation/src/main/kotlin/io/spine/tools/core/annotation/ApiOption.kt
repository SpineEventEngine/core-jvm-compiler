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

import com.google.protobuf.BoolValue
import com.google.protobuf.kotlin.isA
import com.google.protobuf.kotlin.unpack
import io.spine.protobuf.pack
import io.spine.tools.compiler.ast.Option
import io.spine.tools.compiler.ast.TypeInstances
import io.spine.tools.compiler.ast.option
import com.google.protobuf.Any as ProtoAny

/**
 * This enumeration sets semantic correspondence between Protobuf options
 * that declare certain API stability level at various levels of Protobuf code.
 *
 * An option that can be set on a `.proto` file, message, field, or a service.
 * The options are defined in the `options.proto` file.
 * Each item of this enumeration declares their correspondence.
 * If there is no an option for an element of Protobuf code, the value of
 * the property for this level is `null`.
 */
internal enum class ApiOption(
    val fileOption: Option,
    val messageOption: Option,
    val fieldOption: Option? = null,
    val serviceOption: Option? = null,
) {

    BETA(
        fileOption = option("beta_all"),
        messageOption = option("beta_type"),
        fieldOption = option("beta"),
    ),

    EXPERIMENTAL(
        fileOption = option("experimental_all"),
        messageOption = option("experimental_type"),
        fieldOption = option("experimental"),
    ),

    INTERNAL(
        fileOption = option("internal_all"),
        messageOption = option("internal_type"),
        fieldOption = option("internal"),
    ),

    SPI(
        fileOption = option("SPI_all"),
        messageOption = option("SPI_type"),
        serviceOption = option("SPI_service"),
    );

    companion object {

        /**
         * Finds an [ApiOption] matching the given [Option] by its name.
         */
        fun findMatching(option: Option): ApiOption? {
            val optionName = option.name
            return entries.find {
                it.fileOption.name == optionName ||
                it.messageOption.name == optionName ||
                it.fieldOption?.name == optionName ||
                it.serviceOption?.name == optionName
            }
        }
    }
}

/**
 * Creates an option with the given name and `true` value.
 *
 * We set the value to `true` because setting an API option to `false` does
 * not make much sense and is equivalent to not setting it at all.
 */
private fun option(name: String): Option = option {
    this.name = name
    type = TypeInstances.boolean
    value = BoolValue.of(true).pack()
}

/**
 * Tells if the given option is set to `true`.
 */
internal fun ProtoAny.isTrue(): Boolean = isA<BoolValue>() && unpack<BoolValue>().value
