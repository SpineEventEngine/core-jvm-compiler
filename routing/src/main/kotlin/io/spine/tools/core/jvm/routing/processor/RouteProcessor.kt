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

import com.google.devtools.ksp.ApiFeatures
import com.google.devtools.ksp.buildApiFeatures
import com.google.devtools.ksp.processing.CodeGenerator
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.validate
import io.spine.server.route.Route

/**
 * Gathers all functions annotated with [Route] and initiates their processing
 * by [RouteVisitor]s.
 *
 * @see RouteVisitor.process
 */
internal class RouteProcessor(
    private val codeGenerator: CodeGenerator,
    private val logger: KSPLogger
) : SymbolProcessor {

    /**
     * Enables all the API features of KSP, which KSP recommends for every processor.
     *
     * The route checks read only the value [parameters][KSFunctionDeclaration.parameters]
     * of the annotated functions, and these features do not change those parameters.
     * Enabling context parameters makes the validation of the functions also cover
     * the types of their context parameters.
     */
    override val apiFeatures: ApiFeatures = buildApiFeatures {
        enableBackingFields = true
        enableContextParameters = true
    }

    override fun process(resolver: Resolver): List<KSAnnotated> {
        val (valid, deferred) = resolver.getSymbolsWithAnnotation(Route::class.java.canonicalName)
            .partition { it.validate(apiFeatures = apiFeatures) }

        val environment = Environment(resolver, logger, codeGenerator)
        val functions = valid.filterIsInstance<KSFunctionDeclaration>().asSequence()
        RouteVisitor.process(functions, environment)

        return deferred
    }
}
