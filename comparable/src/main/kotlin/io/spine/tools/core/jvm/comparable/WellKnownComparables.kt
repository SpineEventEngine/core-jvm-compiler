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

package io.spine.tools.core.jvm.comparable

import com.google.protobuf.BoolValue
import com.google.protobuf.DoubleValue
import com.google.protobuf.FloatValue
import com.google.protobuf.Int32Value
import com.google.protobuf.Int64Value
import com.google.protobuf.StringValue
import com.google.protobuf.UInt32Value
import com.google.protobuf.UInt64Value

/**
 * Enumerates well-known Protobuf wrappers for primitive data types.
 *
 * These messages are allowed to be used in `compare_by` option without
 * the registry-provided comparator. They consist of a single `value`
 * field of a primitive type, by which they should be compared.
 *
 * See also: [Protobuf Docs | Well-Known Types](https://protobuf.dev/reference/protobuf/google.protobuf/).
 */
internal object WellKnownComparables {

    private val list = listOf(
        BoolValue::class,
        DoubleValue::class,
        FloatValue::class,
        Int32Value::class,
        Int64Value::class,
        UInt32Value::class,
        UInt64Value::class,
        StringValue::class,
    ).map { it.java }

    /**
     * Tells if this [Class] denotes a well-known comparable.
     */
    val Class<*>.isWellKnownComparable
        get() = list.contains(this)
}
