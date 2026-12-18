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

package io.spine.tools.core.jvm.gradle.settings

import com.google.common.collect.ImmutableSet
import com.google.protobuf.Message
import io.spine.protobuf.isDefault
import io.spine.tools.compiler.ast.FilePattern
import io.spine.tools.compiler.ast.FilePatternFactory
import io.spine.tools.core.jvm.settings.ActionMap
import io.spine.tools.gradle.Multiple
import org.gradle.api.Project

/**
 * A configuration for code generation for a certain group of messages joined by a file pattern.
 *
 * @param S The Protobuf type reflecting a snapshot of these settings.
 *
 * @param project The project under which settings are created.
 * @param defaultActions Code generation actions to be executed for the grouped kind of messages.
 */
public abstract class GroupedByFilePatterns<S : Message> internal constructor(
    project: Project,
    defaultActions: ActionMap
) : SettingsWithFields<S>(project, defaultActions) {

    private val file = Multiple(project, FilePattern::class.java)

    /**
     * Sets up the default value for the file pattern.
     *
     * @param pattern
     *         the default value for the pattern.
     */
    public fun convention(pattern: FilePattern) {
        val defaultValue = if (pattern.isDefault()) {
            ImmutableSet.of()
        } else {
            ImmutableSet.of(pattern)
        }
        file.convention(defaultValue)
    }

    /**
     * Obtains the Gradle set property with the file pattern that matches messages in this group.
     */
    public fun patterns(): Set<FilePattern> {
        return file.get()
    }

    /**
     * Specifies a file pattern for this group of messages.
     *
     * Calling this method many times will extend the group to include more types. If a type is
     * declared in a file that matches at least one of the patterns, the type is included in
     * the group.
     *
     * In the example below, all messages declared in files, which either end with `"ids.proto"` or
     * contain the word `"identifiers"` will be included in the group.
     *
     * ```java
     * includeFiles(by().suffix("ids.proto"))
     * includeFiles(by().regex(".*identifiers.*"))
     * ```
     * @see by
     */
    public open fun includeFiles(pattern: FilePattern) {
        file.add(pattern)
    }

    /**
     * Obtains a factory of file patterns for selecting Protobuf files.
     *
     * @see includeFiles
     */
    public fun by(): FilePatternFactory = FilePatternFactory
}
