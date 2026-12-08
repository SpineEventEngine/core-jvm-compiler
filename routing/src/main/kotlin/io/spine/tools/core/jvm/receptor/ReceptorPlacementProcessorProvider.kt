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

package io.spine.tools.core.jvm.receptor

import com.google.auto.service.AutoService
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.processing.SymbolProcessorEnvironment
import com.google.devtools.ksp.processing.SymbolProcessorProvider

/**
 * Creates [ReceptorPlacementProcessor], which rejects receptors that the runtime
 * would never call because of where they are declared.
 *
 * The processor needs the server that declares `Receptors` in the classpath of
 * KSP processors. A project may force an older version of the server for all its
 * configurations, the ones of KSP included. Then the processor could not run,
 * and the provider creates a [DisabledReceptorCheck] instead.
 *
 * @param classLoader The class loader to look for `Receptors` in.
 */
@AutoService(SymbolProcessorProvider::class)
public class ReceptorPlacementProcessorProvider internal constructor(
    private val classLoader: ClassLoader?
) : SymbolProcessorProvider {

    /**
     * Creates the provider that looks for `Receptors` in the classpath
     * of the processor.
     */
    public constructor() : this(ReceptorPlacementProcessorProvider::class.java.classLoader)

    override fun create(environment: SymbolProcessorEnvironment): SymbolProcessor =
        if (canLoadReceptors()) {
            ReceptorPlacementProcessor(environment.logger)
        } else {
            DisabledReceptorCheck(environment.logger)
        }

    /**
     * Tells if `Receptors` can be loaded with the [classLoader].
     *
     * The class is looked up by name, without initializing it: a reference to
     * the class itself would fail with [NoClassDefFoundError] if it is missing.
     */
    private fun canLoadReceptors(): Boolean =
        try {
            Class.forName(RECEPTORS_CLASS, false, classLoader)
            true
        } catch (ignored: ClassNotFoundException) {
            false
        }

    internal companion object {

        /**
         * The name of the annotation that lists the receptors of a handler base class.
         *
         * The provider and [DisabledReceptorCheck] run even when the classpath of KSP
         * processors has no such class. So they refer to it by this name, and they call
         * no code that refers to the types of the server model: such a reference would
         * fail there with [NoClassDefFoundError]. The rest of the check refers to these
         * types directly, since it runs only after the provider finds the class.
         */
        internal const val RECEPTORS_CLASS = "io.spine.server.model.Receptors"
    }
}
