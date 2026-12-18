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

package io.spine.tools.core.jvm.signal.rejection

import com.google.protobuf.BoolValue
import com.google.protobuf.DescriptorProtos.FileOptions.JAVA_MULTIPLE_FILES_FIELD_NUMBER
import com.google.protobuf.DescriptorProtos.FileOptions.JAVA_OUTER_CLASSNAME_FIELD_NUMBER
import com.google.protobuf.DescriptorProtos.FileOptions.JAVA_PACKAGE_FIELD_NUMBER
import io.spine.protobuf.pack
import io.spine.tools.compiler.ast.EnumConstant
import io.spine.tools.compiler.ast.EnumType
import io.spine.tools.compiler.ast.Field
import io.spine.tools.compiler.ast.File
import io.spine.tools.compiler.ast.MessageType
import io.spine.tools.compiler.ast.Option
import io.spine.tools.compiler.ast.PrimitiveType.TYPE_BOOL
import io.spine.tools.compiler.ast.PrimitiveType.TYPE_STRING
import io.spine.tools.compiler.ast.ProtoFileHeader
import io.spine.tools.compiler.ast.Service
import io.spine.tools.compiler.ast.ServiceName
import io.spine.tools.compiler.ast.TypeName
import io.spine.tools.compiler.ast.constantName
import io.spine.tools.compiler.ast.enumConstant
import io.spine.tools.compiler.ast.fieldName
import io.spine.tools.compiler.ast.fieldType
import io.spine.tools.compiler.ast.file
import io.spine.tools.compiler.ast.messageType
import io.spine.tools.compiler.ast.option
import io.spine.tools.compiler.ast.protoFileHeader
import io.spine.tools.compiler.ast.protobufSourceFile
import io.spine.tools.compiler.ast.service
import io.spine.tools.compiler.ast.serviceName
import io.spine.tools.compiler.ast.toPath
import io.spine.tools.compiler.ast.type
import io.spine.tools.compiler.ast.typeName
import io.spine.tools.compiler.protobuf.ProtoFileList
import io.spine.tools.compiler.type.TypeSystem
import io.spine.tools.compiler.value.pack
import io.spine.tools.compiler.ast.enumType as newEnumType
import io.spine.tools.compiler.ast.field as newField

object TypesTestEnv {

    private val protoSourceMultiple: File = file { path = "acme/example/multiple.proto" }
    private val protoSourceSingle: File = file { path = "acme/example/single.proto" }
    private val rejectionsFile: File = file {
        path = "acme/example/cartoon_rejections.proto"
    }
    private val multipleFilesOption: Option = option {
        name = "java_multiple_files"
        number = JAVA_MULTIPLE_FILES_FIELD_NUMBER
        type = type { primitive = TYPE_BOOL }
        value = BoolValue.of(true).pack()
    }
    private val javaPackageOption: Option = option {
        name = "java_package"
        number = JAVA_PACKAGE_FIELD_NUMBER
        type = type { primitive = TYPE_STRING }
        value = "dev.acme.example".pack()
    }
    private val outerClassnameOption: Option = option {
        name = "java_outer_classname"
        number = JAVA_OUTER_CLASSNAME_FIELD_NUMBER
        type = type { primitive = TYPE_STRING }
        value = "CartoonRejections".pack()
    }
    private val multipleFilesHeader: ProtoFileHeader = protoFileHeader {
        file = protoSourceMultiple
        packageName = "acme.example"
        option.add(multipleFilesOption)
        option.add(javaPackageOption)
    }
    private val singleFileHeader: ProtoFileHeader = protoFileHeader {
        file = protoSourceSingle
        packageName = "acme.example"
        option.add(javaPackageOption)
    }
    private val rejectionsProtoHeader: ProtoFileHeader = protoFileHeader {
        file = rejectionsFile
        packageName = "acme.example"
        option.add(javaPackageOption)
        option.add(outerClassnameOption)
    }
    val messageTypeName: TypeName = typeName {
        packageName = multipleFilesHeader.packageName
        simpleName = "Foo"
    }
    val rejectionTypeName: TypeName = typeName {
        packageName = rejectionsProtoHeader.packageName
        simpleName = "CannotDrawCartoon"
    }
    private val stringField: Field = newField {
        type = fieldType { primitive = TYPE_STRING }
        name = fieldName { value = "bar" }
        declaringType = messageTypeName
    }
    private val idField: Field = newField {
        type = fieldType { primitive = TYPE_STRING }
        name = fieldName { value = "uuid" }
        declaringType = messageTypeName
    }
    private val messageType: MessageType = messageType {
        file = protoSourceMultiple
        name = messageTypeName
        field.add(stringField)
    }
    private val rejectionType: MessageType = messageType {
        file = rejectionsFile
        name = rejectionTypeName
        field.add(idField)
    }
    private val enumTypeName: TypeName = typeName {
        packageName = multipleFilesHeader.packageName
        simpleName = "Kind"
    }
    private val undefinedConstant: EnumConstant = enumConstant {
        name = constantName { value = "UNDEFINED" }
        number = 0
        declaredIn = enumTypeName
    }
    private val enumConstant: EnumConstant = enumConstant {
        name = constantName { value = "INSTANCE" }
        number = 1
        declaredIn = enumTypeName
    }
    private val enumType: EnumType = newEnumType {
        file = protoSourceMultiple
        name = enumTypeName
        constant.add(undefinedConstant)
        constant.add(enumConstant)
    }
    private val serviceNameMultiple: ServiceName = serviceName {
        simpleName = "ServiceFromSourceWithMultipleFilesTrue"
        packageName = "multiple.file.sample"
    }
    private val serviceNameSingle: ServiceName = serviceName {
        simpleName = "ServiceFromSourceWithMultipleFilesFalse"
        packageName = "single.file.sample"
    }
    private val serviceFromMultiple: Service = service {
        file = protoSourceMultiple
        name = serviceNameMultiple
    }
    private val serviceFromSingle: Service = service {
        file = protoSourceSingle
        name = serviceNameSingle
    }
    val typeSystem: TypeSystem = run {
        val multipleFilesProto = protobufSourceFile {
            file = protoSourceMultiple
            header = multipleFilesHeader
            type.put(messageTypeName.qualifiedName, messageType)
            enumType.put(enumTypeName.qualifiedName, TypesTestEnv.enumType)
            service.put(serviceNameMultiple.qualifiedName, serviceFromMultiple)
        }
        val singleFileProto = protobufSourceFile {
            file = protoSourceSingle
            header = singleFileHeader
            service.put(serviceNameSingle.qualifiedName, serviceFromSingle)
        }
        val rejections = protobufSourceFile {
            file = rejectionsFile
            header = rejectionsProtoHeader
            type.put(rejectionTypeName.qualifiedName, rejectionType)
        }
        val compiledProtoFiles = ProtoFileList(
            listOf(protoSourceMultiple, protoSourceSingle, rejectionsFile).map {
                it.toPath().toFile()
            }
        )
        val definitions = setOf(
            multipleFilesProto,
            singleFileProto,
            rejections
        )
        TypeSystem(compiledProtoFiles, definitions)
    }
}
