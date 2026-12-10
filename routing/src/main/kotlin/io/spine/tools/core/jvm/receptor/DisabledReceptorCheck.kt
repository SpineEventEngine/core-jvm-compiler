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

import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.symbol.KSAnnotated
import io.spine.tools.core.jvm.receptor.ReceptorPlacementProcessorProvider.Companion.RECEPTORS_CLASS

/**
 * Stands for [ReceptorPlacementProcessor] when the classpath of KSP processors
 * has no `Receptors`, or a server too old for the check, so the check could not run.
 *
 * If the compiled module sees `Receptors`, it is built against a server that
 * rejects misplaced receptors at runtime, so the processor warns that the check
 * at compile time is off. Otherwise, the module does not use such a server,
 * and there is nothing to check.
 *
 * The processor calls no code that refers to the types of the server model,
 * since the classpath of KSP processors may have no such types.
 *
 * @param logger The logger to report the warning to.
 */
internal class DisabledReceptorCheck(
    private val logger: KSPLogger
) : SymbolProcessor {

    /**
     * Tells if the warning is already reported, so that it is reported once,
     * not in every round.
     */
    private var warned = false

    override fun process(resolver: Resolver): List<KSAnnotated> {
        if (!warned && resolver.seesReceptors()) {
            logger.warn(WARNING)
            warned = true
        }
        return emptyList()
    }

    /**
     * Tells if the compiled module sees `Receptors`.
     *
     * The class is looked up directly rather than with the helpers of the package:
     * a change to them could make this processor refer to the types of the server model.
     */
    private fun Resolver.seesReceptors(): Boolean =
        getClassDeclarationByName(getKSNameFromString(RECEPTORS_CLASS)) != null

    private companion object {

        /**
         * The warning saying that the check is off.
         */
        const val WARNING = "Misplaced receptors are not checked at compile time:" +
                " the classpath of KSP processors has a version of `spine-server`" +
                " older than the check needs, while the compiled code uses one with" +
                " `$RECEPTORS_CLASS`." +
                " Make sure that the project does not force an older version of" +
                " `spine-server` for the KSP configurations."
    }
}
