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
import io.spine.base.CommandMessage
import io.spine.core.CommandContext
import io.spine.tools.core.jvm.ksp.processor.qualifiedRef
import io.spine.tools.core.jvm.ksp.processor.ref

internal class CommandRouteSignature(
    environment: Environment
) : RouteSignature<CommandRouteFun>(
    CommandMessage::class.java,
    CommandContext::class.java,
    environment
) {
    override fun matchDeclaringClass(
        fn: KSFunctionDeclaration,
        declaringClass: EntityClass
    ): Boolean = environment.run {
        val isAggregate = aggregateClass.isAssignableFrom(declaringClass.type)
        val isProcessManager = processManagerClass.isAssignableFrom(declaringClass.type)
        val match = isAggregate || isProcessManager
        if (!match) {
            val parent = declaringClass.superClass()
            logger.error(
                "A command routing function can be declared in a class derived" +
                        " from ${processManagerClass.ref} or ${aggregateClass.ref}." +
                        " Encountered: ${parent.qualifiedRef}.",
            fn)
        }
        return match
    }

    override fun create(
        fn: KSFunctionDeclaration,
        declaringClass: EntityClass,
        parameters: Pair<KSType, KSType?>,
        returnType: KSType
    ): CommandRouteFun = CommandRouteFun(fn, declaringClass, parameters, returnType)
}
