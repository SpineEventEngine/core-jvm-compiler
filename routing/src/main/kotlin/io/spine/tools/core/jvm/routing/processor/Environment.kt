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

import com.google.devtools.ksp.processing.CodeGenerator
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.symbol.KSType
import io.spine.server.aggregate.Aggregate
import io.spine.server.entity.Entity
import io.spine.server.procman.ProcessManager
import io.spine.server.projection.Projection
import io.spine.server.route.CommandRouting
import io.spine.server.route.EventRouting
import io.spine.server.route.MessageRouting
import io.spine.server.route.StateUpdateRouting
import io.spine.server.route.setup.CommandRoutingSetup
import io.spine.server.route.setup.EventRoutingSetup
import io.spine.server.route.setup.StateRoutingSetup
import io.spine.tools.core.jvm.ksp.processor.toType
import kotlin.reflect.KClass

/**
 * Provides instances required for resolving types or reporting errors or warnings.
 */
internal class Environment(
    val resolver: Resolver,
    val logger: KSPLogger,
    val codeGenerator: CodeGenerator
) {
    val entityInterface by lazy { Entity::class.toType(resolver) }
    val aggregateClass by lazy { Aggregate::class.toType(resolver) }
    val projectionClass by lazy { Projection::class.toType(resolver) }
    val processManagerClass by lazy { ProcessManager::class.toType(resolver) }
    val setClass by lazy { Set::class.toType(resolver) }

    val commandRoutingSetup = SetupType(CommandRoutingSetup::class, CommandRouting::class)
    val eventRoutingSetup = SetupType(EventRoutingSetup::class, EventRouting::class)
    val stateRoutingSetup = SetupType(StateRoutingSetup::class, StateUpdateRouting::class)

    inner class SetupType(
        val cls: KClass<out Any>,
        val routingClass: KClass<out MessageRouting<*, *, *, *, *>>
    ) {
        val type: KSType by lazy { cls.toType(resolver) }
    }
}

