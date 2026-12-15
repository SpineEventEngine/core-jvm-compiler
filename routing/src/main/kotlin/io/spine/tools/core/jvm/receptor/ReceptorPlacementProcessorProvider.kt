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
 * Creates [ReceptorPlacementProcessor], which rejects methods marked with receptor
 * annotations that cannot be receptors of their handler classes.
 *
 * The processor needs the server that declares `Receptors` and the rest of the API
 * of the check in the classpath of KSP processors. A project may force an older version
 * of the server for all its configurations, the ones of KSP included. Then the processor
 * could not run, and the provider creates a [DisabledReceptorCheck] instead.
 *
 * @param classLoader The class loader to look for the API of the check in.
 * @param probeApi Calls the functions of the API that the check needs, failing with
 *   a [LinkageError] if the server does not have one of them.
 */
@AutoService(SymbolProcessorProvider::class)
public class ReceptorPlacementProcessorProvider internal constructor(
    private val classLoader: ClassLoader?,
    private val probeApi: () -> Unit = { probeServerApi() }
) : SymbolProcessorProvider {

    /**
     * Creates the provider that looks for the API of the check in the classpath
     * of the processor.
     */
    public constructor() : this(ReceptorPlacementProcessorProvider::class.java.classLoader)

    override fun create(environment: SymbolProcessorEnvironment): SymbolProcessor =
        if (canLoadServerApi() && canCallServerApi()) {
            ReceptorPlacementProcessor(environment.logger)
        } else {
            DisabledReceptorCheck(environment.logger)
        }

    /**
     * Tells if all the [classes of the server API][SERVER_API_CLASSES] that the check
     * needs can be loaded with the [classLoader].
     *
     * The classes are looked up by name, without initializing them: a reference to
     * a class itself would fail with [NoClassDefFoundError] if it is missing.
     */
    private fun canLoadServerApi(): Boolean =
        try {
            SERVER_API_CLASSES.forEach { Class.forName(it, false, classLoader) }
            true
        } catch (ignored: ClassNotFoundException) {
            false
        }

    /**
     * Tells if the server has the functions that the check needs.
     *
     * A server may have all the [classes][SERVER_API_CLASSES], but not a function added
     * to one of them later. A call of such a function fails with [NoSuchMethodError],
     * which is a [LinkageError].
     */
    private fun canCallServerApi(): Boolean =
        try {
            probeApi()
            true
        } catch (ignored: LinkageError) {
            false
        }

    internal companion object {

        /**
         * The name of the annotation that lists the receptors of a handler base class.
         *
         * The provider and [DisabledReceptorCheck] run even when the classpath of KSP
         * processors has no such class. They refer to it by this name and call no code
         * that refers to the types of the server model, since such a reference would fail
         * there with [NoClassDefFoundError]. The rest of the check runs only after
         * the provider finds the class, so it refers to these types directly.
         */
        const val RECEPTORS_CLASS = "io.spine.server.model.Receptors"

        /**
         * The classes of the server API that the check needs.
         *
         * Besides [RECEPTORS_CLASS], these are the classes added to the server after it,
         * together with the functions describing static receptors, receptor accessors,
         * and deprecated results, with the rules for the signatures of receptors
         * and the texts about them, and with the kinds of abstract types. A server that
         * has `Receptors` but not them is too old for the check, which would fail on it
         * with [NoClassDefFoundError].
         */
        val SERVER_API_CLASSES: List<String> = listOf(
            RECEPTORS_CLASS,
            "io.spine.server.model.PropertyAccessor",
            "io.spine.server.model.DeprecatedResults",
            "io.spine.server.model.ReceptorRules",
            "io.spine.server.model.SignatureTexts",
            "io.spine.server.model.AbstractTypeKind"
        )
    }
}
