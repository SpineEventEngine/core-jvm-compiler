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

import com.google.common.base.MoreObjects
import io.spine.tools.core.jvm.settings.MessageGroup
import io.spine.tools.core.jvm.settings.Pattern
import io.spine.tools.core.jvm.settings.messageGroup
import io.spine.type.shortDebugString
import org.gradle.api.Project

/**
 * Codegen settings for messages that match a certain pattern.
 *
 * @param project The project for which settings are created.
 * @property pattern The pattern to select message types.
 *
 * @constructor Creates an instance of settings for the given project and the specified pattern.
 *
 * @see CoreJvmCompilerSettings.forMessages
 */
public class MessageGroupSettings internal constructor(
    project: Project,
    private val pattern: Pattern
) : SettingsWithFields<MessageGroup>(project) {

    override fun toProto(): MessageGroup {
        return messageGroup {
            pattern = this@MessageGroupSettings.pattern
            actions = actions()
        }
    }

    override fun toString(): String {
        return MoreObjects.toStringHelper(this)
            .add("pattern", pattern.shortDebugString())
            .toString()
    }
}
