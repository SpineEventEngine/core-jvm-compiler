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

import io.spine.annotation.VisibleForTesting
import com.google.devtools.ksp.symbol.KSFunctionDeclaration

/**
 * The helper class that transforms the incoming sequence with [functions] into
 * a list containing [CommandRouteFun], [EventRouteFun], or [StateUpdateRouteFun].
 *
 * If a function is not recognized to be one of these types,
 * the compilation terminates with an error.
 */
internal class Qualifier(
    private val functions: Sequence<KSFunctionDeclaration>,
    private val environment: Environment
) {
    private val commandRoutes = CommandRouteSignature(environment)
    private val eventRoutes = EventRouteSignature(environment)
    private val stateRoutes = StateUpdateRouteSignature(environment)

    /**
     * Transforms the incoming sequence of [KSFunctionDeclaration] instances
     * into the list of [RouteFun] by analyzing their signatures.
     *
     * Each function goes through [common checks][KSFunctionDeclaration.commonChecks].
     * Failed checks are reported as errors via [Environment.logger].
     *
     * If at least one error is detected, the function terminates with [IllegalStateException]
     * after all the functions are checked.
     */
    fun run(): List<RouteFun> {
        val result = mutableListOf<RouteFun>()
        functions.forEach { fn ->
            if (!fn.commonChecks(environment)) {
                return@forEach
            }
            val declaringClass = fn.declaringClass(environment)
                ?: return@forEach

            val qualified = qualify(fn, declaringClass)
            if (qualified != null) {
                result.add(qualified)
            } else {
                environment.logger.error(
                    "$errorMsgPrefix`${fn.qualifiedName?.asString()}`.", fn
                )
            }
        }
        return result
    }

    @Suppress("ReturnCount")
    private fun qualify(fn: KSFunctionDeclaration, declaringClass: EntityClass): RouteFun? {
        commandRoutes.match(fn, declaringClass)?.let {
            return it
        } ?: eventRoutes.match(fn, declaringClass)?.let {
            return it
        } ?: stateRoutes.match(fn, declaringClass)?.let {
            return it
        }
        return null
    }

    companion object {

        /**
         * The prefix used by [Qualifier] for reporting a function
         * that was not recognized as a valid routing function.
         */
        @VisibleForTesting
        const val errorMsgPrefix = "Unqualified function encountered: "
    }
}
