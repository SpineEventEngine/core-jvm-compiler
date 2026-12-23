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

package io.spine.tools.core.jvm.field

import io.kotest.matchers.types.shouldBeInstanceOf
import io.spine.tools.core.jvm.field.given.farmDeclaration
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`FieldType` should")
internal class FieldTypeSpec {

    @Test
    fun `create a map field type for a map field`() {
        FieldType.of(farmDeclaration("barns_by_name")).shouldBeInstanceOf<MapFieldType>()
    }

    @Test
    fun `create a repeated field type for a repeated field`() {
        FieldType.of(farmDeclaration("tags")).shouldBeInstanceOf<RepeatedFieldType>()
    }

    @Test
    fun `create a singular field type for an ordinary field`() {
        FieldType.of(farmDeclaration("name")).shouldBeInstanceOf<SingularFieldType>()
    }
}
