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

package io.spine.tools.core.jvm.field.given

import com.google.protobuf.Descriptors.FieldDescriptor
import io.spine.code.proto.FieldDeclaration
import io.spine.tools.core.jvm.given.base.Farm

/**
 * Obtains the descriptor of the [Farm] field with the given name.
 */
internal fun farmField(name: String): FieldDescriptor =
    Farm.getDescriptor().findFieldByName(name)
        ?: error("The field `$name` is not declared in `Farm`.")

/**
 * Obtains the declaration of the [Farm] field with the given name.
 */
internal fun farmDeclaration(name: String): FieldDeclaration =
    FieldDeclaration(farmField(name))
