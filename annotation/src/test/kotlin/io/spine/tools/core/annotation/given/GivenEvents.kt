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

package io.spine.tools.core.annotation.given

import com.google.protobuf.BoolValue
import io.spine.protobuf.pack
import io.spine.tools.compiler.ast.Field
import io.spine.tools.compiler.ast.Option
import io.spine.tools.compiler.ast.PrimitiveType
import io.spine.tools.compiler.ast.ServiceName
import io.spine.tools.compiler.ast.TypeInstances
import io.spine.tools.compiler.ast.TypeName
import io.spine.tools.compiler.ast.field
import io.spine.tools.compiler.ast.fieldName
import io.spine.tools.compiler.ast.fieldType
import io.spine.tools.compiler.ast.file
import io.spine.tools.compiler.ast.option
import io.spine.tools.compiler.ast.serviceName
import io.spine.tools.compiler.ast.typeName
import io.spine.tools.core.annotation.event.FileOptionMatched
import io.spine.tools.core.annotation.event.fileOptionMatched

/**
 * Creates a boolean option with the given name and the `true` value.
 */
internal fun apiOption(name: String): Option = option {
    this.name = name
    type = TypeInstances.boolean
    value = BoolValue.of(true).pack()
}

/**
 * Creates a `string` field with the given name declared in the given type.
 */
internal fun stringField(name: String, declaredIn: TypeName): Field = field {
    this.name = fieldName { value = name }
    declaringType = declaredIn
    type = fieldType { primitive = PrimitiveType.TYPE_STRING }
}

/**
 * The proto file used by the test events.
 */
internal val testFile = file {
    path = "given/annotation/test_types.proto"
}

/**
 * The name of a message type used by the test events.
 */
internal val messageName: TypeName = typeName {
    packageName = "given.annotation"
    simpleName = "TestMessage"
}

/**
 * The name of an enum type used by the test events.
 */
internal val enumName: TypeName = typeName {
    packageName = "given.annotation"
    simpleName = "TestEnum"
}

/**
 * The name of a service used by the test events.
 */
internal val serviceTestName: ServiceName = serviceName {
    packageName = "given.annotation"
    simpleName = "TestService"
}

/**
 * Creates a [FileOptionMatched] event with the message type as the target.
 */
internal fun fileOptionMatchedWithMessage(): FileOptionMatched = fileOptionMatched {
    file = testFile
    fileOption = apiOption("internal_all")
    messageType = messageName
    assumed = apiOption("internal_type")
}

/**
 * Creates a [FileOptionMatched] event with the enum type as the target.
 */
internal fun fileOptionMatchedWithEnum(): FileOptionMatched = fileOptionMatched {
    file = testFile
    fileOption = apiOption("internal_all")
    enumType = enumName
    assumed = apiOption("internal_type")
}

/**
 * Creates a [FileOptionMatched] event with the service as the target.
 */
internal fun fileOptionMatchedWithService(): FileOptionMatched = fileOptionMatched {
    file = testFile
    fileOption = apiOption("SPI_all")
    service = serviceTestName
    assumed = apiOption("SPI_service")
}
