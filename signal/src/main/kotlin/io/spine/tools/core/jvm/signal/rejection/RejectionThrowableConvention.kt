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

import io.spine.protobuf.isNotDefault
import io.spine.tools.compiler.ast.TypeName
import io.spine.tools.compiler.jvm.BaseJavaConvention
import io.spine.tools.compiler.jvm.ClassName
import io.spine.tools.compiler.jvm.javaPackage
import io.spine.tools.compiler.type.Declaration
import io.spine.tools.compiler.type.TypeSystem
import io.spine.tools.code.Java

/**
 * A convention that governs Java Rejection-Throwable class declarations.
 *
 * The convention only defines a declaration for rejection message types. Any other types are
 * undefined and thus result in the [declarationFor] method returning `null`.
 */
public class RejectionThrowableConvention(
    typeSystem: TypeSystem
) : BaseJavaConvention<TypeName, ClassName>(typeSystem) {

    @Suppress("ReturnCount")
    override fun declarationFor(name: TypeName): Declaration<Java, ClassName>? {
        val declaration = typeSystem.findMessage(name) ?: return null
        val (msg, header) = declaration
        val fileName = header.file.path
        if (!fileName.endsWith("rejections.proto") // Not a rejection message.
            || msg.declaredIn.isNotDefault()       // Not a top-level message.
        ) {
            return null
        }
        val packageName = header.javaPackage()
        val simpleName = name.simpleName
        val cls = ClassName(packageName, simpleName)
        return Declaration(cls, cls.javaFile)
    }
}
