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
import io.spine.base.EventMessage
import io.spine.core.EventContext
import io.spine.tools.core.jvm.ksp.processor.qualifiedRef
import io.spine.tools.core.jvm.ksp.processor.ref

internal class EventRouteSignature(
    environment: Environment
) : RouteSignature<EventRouteFun>(
    EventMessage::class.java,
    EventContext::class.java,
    environment
) {
    override fun matchDeclaringClass(
        fn: KSFunctionDeclaration,
        declaringClass: EntityClass
    ): Boolean = environment.run {
        val isAggregate = aggregateClass.isAssignableFrom(declaringClass.type)
        val isProjection = projectionClass.isAssignableFrom(declaringClass.type)
        val isProcessManager = processManagerClass.isAssignableFrom(declaringClass.type)
        val match = isAggregate || isProjection || isProcessManager
        if (!match) {
            val parent = declaringClass.superClass()
            logger.error(
                "An event routing function can be declared in a class derived" +
                        " from ${processManagerClass.ref} or ${aggregateClass.ref} or" +
                        " ${projectionClass.ref}." +
                        " Encountered: ${parent.qualifiedRef}.",
            fn)
        }
        return match
    }

    @Suppress("ReturnCount") // Prefer a sooner exit to reduce nesting.
    override fun matchReturnType(
        fn: KSFunctionDeclaration,
        declaringClass: EntityClass
    ): KSType? = environment.run {
        val unicast = super.matchReturnType(fn, declaringClass)
        if (unicast != null) {
            return unicast
        }
        // Return type is not the entity ID.
        val returnType = fn.returnType?.resolve()!!
        if (!setClass.isAssignableFrom(returnType)) {
            logger.error(
                "A routing function for events routed to" +
                        " `$declaringClass` must return either an identifier" +
                        " of the type ${declaringClass.idClass.qualifiedRef}" +
                        " or a ${setClass.ref} of entity identifiers." +
                        " Encountered: ${returnType.qualifiedRef}.",
                fn
            )
            return null
        }
        // The returned type is a `Set`. Let's check the generic argument.
        val firstArg = returnType.arguments.firstOrNull()
        if (firstArg == null) {
            logger.error(
                "A multicast routing function for events must return" +
                        " a `Set` whose generic argument is an entity identifier." +
                        " Encountered: no argument.",
                fn
            )
            return null
        }
        val argumentClass = firstArg.type!!.resolve()
        if (!declaringClass.idClass.isAssignableFrom(argumentClass)) {
            logger.error(
                "A multicast routing function for events must return" +
                        " a `Set` whose generic argument is an entity identifier." +
                        " Expected: ${declaringClass.idClass.ref}." +
                        " Encountered: ${argumentClass.qualifiedRef}.",
                fn
            )
            return null
        }
        return returnType
    }

    override fun create(
        fn: KSFunctionDeclaration,
        declaringClass: EntityClass,
        parameters: Pair<KSType, KSType?>,
        returnType: KSType
    ): EventRouteFun = EventRouteFun(fn, declaringClass, parameters, returnType)
}
