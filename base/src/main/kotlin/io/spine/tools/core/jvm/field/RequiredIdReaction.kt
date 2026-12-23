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

import com.google.protobuf.DescriptorProtos.FieldDescriptorProto
import com.google.protobuf.DescriptorProtos.FieldDescriptorProto.Type.TYPE_ENUM
import com.google.protobuf.DescriptorProtos.FieldDescriptorProto.Type.TYPE_MESSAGE
import io.spine.annotation.VisibleForTesting
import io.spine.base.Identifier
import io.spine.option.OptionsProto
import io.spine.server.event.NoReaction
import io.spine.server.event.asA
import io.spine.server.tuple.EitherOf2
import io.spine.tools.compiler.Compilation
import io.spine.tools.compiler.ast.Field
import io.spine.tools.compiler.ast.FieldType
import io.spine.tools.compiler.ast.File
import io.spine.tools.compiler.ast.PrimitiveType
import io.spine.tools.compiler.ast.PrimitiveType.PT_UNKNOWN
import io.spine.tools.compiler.ast.PrimitiveType.UNRECOGNIZED
import io.spine.tools.compiler.ast.TypeName
import io.spine.tools.compiler.ast.event.TypeDiscovered
import io.spine.tools.compiler.ast.findOption
import io.spine.tools.compiler.ast.name
import io.spine.tools.compiler.ast.qualifiedName
import io.spine.tools.compiler.ast.ref
import io.spine.tools.compiler.check
import io.spine.tools.compiler.plugin.Reaction
import io.spine.tools.validation.event.RequiredFieldDiscovered
import io.spine.tools.validation.event.requiredFieldDiscovered
import io.spine.tools.validation.option.required.RequiredFieldSupport.isSupported

/**
 * An abstract base for reactions that control whether an ID field
 * should be implicitly validated as required.
 *
 * The ID of a signal message or an entity state is the first field
 * declared in the type, disregarding the index of the proto field.
 *
 * The ID field is assumed as required for commands and entity states,
 * unless it is specifically marked otherwise using the field options.
 *
 * Implementations define the ways of discovering signal and entity
 * state messages.
 */
public abstract class RequiredIdReaction : Reaction<TypeDiscovered>() {

    /**
     * Controls whether the given ID [field] should be implicitly validated
     * as required.
     *
     * The method first checks that the [field] has a type supported for an ID:
     * a `string`, a 32-bit or 64-bit integer, an `enum`, or a `Message`. A `repeated`
     * field, a `map`, or a field of any other type (such as `bool`, `float`, `double`,
     * or `bytes`) is rejected with a compilation error before the
     * conditions below are evaluated.
     * See `io.spine.base.Identifier` for the supported identifier types.
     *
     * Then the method emits [RequiredFieldDiscovered] event if the following
     * conditions are met:
     *
     * 1. The field does not have the `(required)` option specified explicitly.
     *   If it has, the field is handled by
     *   `io.spine.tools.validation.option.required.RequiredReaction` of
     *   the Validation Compiler.
     *
     * 2. The field type is not the singular `google.protobuf.Empty` message.
     *   Otherwise, the method reports a compilation error because an implicitly
     *   required `Empty` field can never be satisfied. A `repeated` or `map` field —
     *   including one of `Empty` — is already rejected by the ID-type check above,
     *   so only a singular `Empty` message reaches this point.
     *
     * 3. The field type is supported by the option.
     *
     * The method emits [NoReaction] in case of violation of conditions (1) or (3).
     *
     * @param field The ID field.
     * @param file The file declaring the type which owns the [field].
     * @param message The error message for the violation.
     */
    @Suppress("ReturnCount") // Prefer sooner exit and precise conditions.
    protected fun withField(
        field: Field,
        file: File,
        message: String
    ): EitherOf2<RequiredFieldDiscovered, NoReaction> {
        checkIdTypeSupported(field, file)

        val requiredOption = field.findOption(OptionsProto.required)
        if (requiredOption != null) {
            return ignore()
        }

        checkFieldIsNotEmpty(field, file)

        val fieldTypeUnsupported = field.type.isSupported().not()
        if (fieldTypeUnsupported) {
            return ignore()
        }

        return requiredFieldDiscovered {
            id = field.ref
            defaultErrorMessage = message
            subject = field
        }.asA()
    }
}

/**
 * Reports a compilation error if the type of the given ID [field] is not supported.
 *
 * By convention, an ID field must be a `string`, a 32-bit or 64-bit integer, an `enum`,
 * or a `Message`. A `repeated` field, a `map`, or a field of any other type (such as
 * `bool`, `float`, `double`, or `bytes`) is rejected at compile time.
 *
 * See [io.spine.base.Identifier] for the supported identifier types.
 *
 * @see io.spine.base.Identifier
 */
private fun checkIdTypeSupported(field: Field, file: File) =
    Compilation.check(field.type.isSupportedIdType(), file, field.span) {
        "The ID field `${field.qualifiedName}` of type `${field.type.name}`" +
                " is not supported. An ID field must be a `string`," +
                " a 32-bit or 64-bit integer, an `enum`, or a `Message`." +
                " It cannot be a `bool`, `float`, `double`, `bytes`," +
                " `repeated`, or `map` field." +
                " Please change the type of the field."
    }

/**
 * Tells if this [FieldType] is one of the types supported for an ID field.
 *
 * This is a thin adapter over [io.spine.base.Identifier], which is the single source of
 * truth for the supported identifier types. The Compiler-AST [PrimitiveType] is bridged to
 * the protobuf [FieldDescriptorProto.Type] it mirrors, and the singular message and enum
 * kinds are mapped to [TYPE_MESSAGE] and [TYPE_ENUM]. A `repeated` or a `map` field is never
 * an identifier regardless of its element type, so those kinds are rejected here.
 *
 * @see io.spine.base.Identifier.isSupportedIdType
 */
@VisibleForTesting
internal fun FieldType.isSupportedIdType(): Boolean = when {
    isMessage -> Identifier.isSupportedIdType(TYPE_MESSAGE)
    isEnum -> Identifier.isSupportedIdType(TYPE_ENUM)
    isPrimitive -> primitive.toProtoType()?.let { Identifier.isSupportedIdType(it) } ?: false
    else -> false
}

/**
 * Converts this Compiler-AST [PrimitiveType] to the protobuf [FieldDescriptorProto.Type]
 * with the same name, or `null` if there is no protobuf counterpart.
 *
 * The constant names of [PrimitiveType] match those of [FieldDescriptorProto.Type] for every
 * scalar type, so the conversion is by name. The synthetic [PT_UNKNOWN] and [UNRECOGNIZED]
 * values have no protobuf counterpart and map to `null`.
 */
@VisibleForTesting
internal fun PrimitiveType.toProtoType(): FieldDescriptorProto.Type? =
    if (this == PT_UNKNOWN || this == UNRECOGNIZED) {
        null
    } else {
        FieldDescriptorProto.Type.valueOf(name)
    }

/**
 * Reports a compilation error if the type of the given [field] is
 * `google.protobuf.Empty`.
 *
 * An implicitly required ID field of type `Empty` cannot be satisfied at runtime:
 * every `Empty` instance equals the default value, so the generated required-check
 * is always violated. Such a field is therefore rejected at compile time, mirroring
 * the check performed by the Validation Compiler for the explicit `(required)` option.
 * A `repeated` or `map` of `Empty` is already rejected earlier as an unsupported ID type.
 */
private fun checkFieldIsNotEmpty(field: Field, file: File) =
    Compilation.check(!field.type.refersToEmpty(), file, field.span) {
        "The field `${field.qualifiedName}` of type `${field.type.name}` is assumed to be" +
                " `(required)` by convention, but `google.protobuf.Empty` has no fields and" +
                " its instances are always equal to the default value." +
                " Please change the type of the field."
    }

/**
 * Tells if this [FieldType] is `google.protobuf.Empty`.
 */
private fun FieldType.refersToEmpty(): Boolean = isMessage && message.isProtobufEmpty

private val TypeName.isProtobufEmpty: Boolean
    get() = packageName == "google.protobuf" && simpleName == "Empty"
