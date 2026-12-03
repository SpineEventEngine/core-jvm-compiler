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

import io.spine.annotation.VisibleForTesting
import io.spine.tools.compiler.ast.ProtobufSourceFile
import io.spine.tools.compiler.jvm.javaMultipleFiles
import io.spine.tools.compiler.jvm.javaOuterClassName
import io.spine.tools.core.jvm.JAVA_MULTIPLE_FILES

/**
 * The suffix required for the outer Java class name generated for a rejection file.
 */
private const val REJECTIONS_CLASS_SUFFIX: String = "Rejections"

/**
 * The name of the `java_outer_classname` Protobuf file option.
 */
private const val OUTER_CLASS_NAME: String = "java_outer_classname"

/**
 * Ensures that this rejection file is configured according to the conventions required
 * for generating [RejectionThrowable][io.spine.base.RejectionThrowable] classes.
 *
 * Rejection messages are generated as nested classes of a single outer class so that
 * the top-level throwable classes generated for the rejections do not clash with
 * the rejection message classes of the same simple name. Therefore, a rejection file must:
 *
 *  1. Have the `java_multiple_files` option set to `false`, or not declare it at all.
 *  2. Have the `java_outer_classname` option end with `"Rejections"`, or not declare it at all.
 *
 * The method is expected to be called only for files recognized as rejection files,
 * i.e., those with the `rejections.proto` name suffix.
 *
 * @throws IllegalArgumentException if the file violates one of the conventions above.
 *   The message of the exception explains the violation and the way to fix it.
 */
@VisibleForTesting
public fun ProtobufSourceFile.checkRejectionConventions() {
    checkNotMultipleFiles()
    checkOuterClassName()
}

private fun ProtobufSourceFile.checkNotMultipleFiles() {
    require(!header.javaMultipleFiles()) {
        "The rejection file `${file.path}` has the `$JAVA_MULTIPLE_FILES` option set to `true`." +
                " Rejection messages must be generated into a single Java source file so that" +
                " the generated throwable classes do not clash with the rejection message" +
                " classes of the same name." +
                " Please set the `$JAVA_MULTIPLE_FILES` option to `false` or remove the option."
    }
}

private fun ProtobufSourceFile.checkOuterClassName() {
    val outerClassName = outerClassName()
    require(outerClassName.endsWith(REJECTIONS_CLASS_SUFFIX)) {
        "The rejection file `${file.path}` has the outer Java class name `$outerClassName`" +
                " which does not end with `$REJECTIONS_CLASS_SUFFIX`." +
                " Please make the `$OUTER_CLASS_NAME` option value end with" +
                " `$REJECTIONS_CLASS_SUFFIX`, or remove the option to derive the name" +
                " from the file name."
    }
}

/**
 * Obtains the name of the outer Java class generated for this rejection file.
 */
internal fun ProtobufSourceFile.outerClassName(): String = header.javaOuterClassName()
