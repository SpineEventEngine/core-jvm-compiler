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

package io.spine.tools.core.annotation

import io.spine.tools.compiler.ast.ServiceName
import io.spine.tools.compiler.ast.TypeName
import io.spine.tools.core.annotation.event.FileOptionMatched
import io.spine.tools.core.annotation.event.FileOptionMatched.TargetCase.ENUM_TYPE
import io.spine.tools.core.annotation.event.FileOptionMatched.TargetCase.MESSAGE_TYPE
import io.spine.tools.core.annotation.event.FileOptionMatched.TargetCase.SERVICE

/**
 * A routing function that obtains a single-item set for the target entity,
 * IFF the target is a `messageType`. Otherwise, returns an empty set.
 */
internal fun FileOptionMatched.toMessageTypeName(): Set<TypeName> =
    if (targetCase == MESSAGE_TYPE) {
        setOf(messageType)
    } else {
        setOf()
    }

/**
 * A routing function that obtains a single-item set for the target entity,
 * IFF the target is a `enumType`. Otherwise, returns an empty set.
 */
internal fun FileOptionMatched.toEnumTypeName(): Set<TypeName> =
    if (targetCase == ENUM_TYPE) {
        setOf(enumType)
    } else {
        setOf()
    }

/**
 * A routing function that obtains a single-item set for the target entity,
 * IFF the target is a `service`. Otherwise, returns an empty set.
 */
internal fun FileOptionMatched.toServiceName(): Set<ServiceName> =
    if (targetCase == SERVICE) {
        setOf(service)
    } else {
        setOf()
    }
