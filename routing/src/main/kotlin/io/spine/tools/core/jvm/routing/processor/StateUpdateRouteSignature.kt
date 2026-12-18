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

package io.spine.tools.core.jvm.routing.processor

import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.KSType
import io.spine.base.EntityState
import io.spine.core.EventContext

internal class StateUpdateRouteSignature(
    environment: Environment
) : RouteSignature<StateUpdateRouteFun>(
    EntityState::class.java,
    EventContext::class.java,
    environment
) {
    override fun matchDeclaringClass(
        fn: KSFunctionDeclaration,
        declaringClass: EntityClass
    ): Boolean = environment.run {
        val isProjection = projectionClass.isAssignableFrom(declaringClass.type)
        val isProcessManager = processManagerClass.isAssignableFrom(declaringClass.type)
        return isProjection || isProcessManager
    }

    override fun create(
        fn: KSFunctionDeclaration,
        declaringClass: EntityClass,
        parameters: Pair<KSType, KSType?>,
        returnType: KSType
    ): StateUpdateRouteFun = StateUpdateRouteFun(fn, declaringClass, parameters, returnType)
}
