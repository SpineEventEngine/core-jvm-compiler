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

import com.google.devtools.ksp.getDeclaredFunctions
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import io.spine.server.model.HandlerKind
import io.spine.tools.core.jvm.ksp.processor.diagRef

/**
 * Reports the receptors that a concrete handler class inherits from its superclasses
 * without overriding them.
 *
 * The runtime collects the receptors of a handler class only among the methods
 * declared in the class itself. A receptor declared in a superclass is called only
 * if the class overrides it with the same annotation. A private or static method
 * cannot be overridden, so it is always reported.
 *
 * A superclass declares the contract of a receptor for its descendants with
 * [ContractFor][io.spine.core.ContractFor]. It is not a receptor annotation,
 * so a method that carries only `@ContractFor` is not reported.
 *
 * If a method overridden in the superclasses carries the same receptor annotation
 * in several of its declarations, only the most derived of them is reported.
 *
 * @param resolver The resolver of the current round, which tells if a function
 *  overrides another one.
 * @param logger The logger to report errors to.
 */
internal class InheritedReceptors(
    private val resolver: Resolver,
    private val logger: KSPLogger
) {

    /**
     * Reports the receptors of the given [kind] that the given class
     * inherits without overriding.
     *
     * The errors are reported at the class.
     */
    fun check(cls: KSClassDeclaration, kind: HandlerKind) {
        if (cls.isSuppressed()) {
            return
        }
        val ownFunctions = cls.getDeclaredFunctions().toList()
        val candidates = candidates(cls, kind)
        candidates.forEachIndexed { index, candidate ->
            // The candidates go from the closest superclass to the most distant one,
            // so a candidate may be overridden only by those preceding it.
            val closerCandidates = candidates.subList(0, index)
            kind.receptors
                .filter { candidate.hasAnnotation(it) }
                .filterNot { closerCandidates.overrides(candidate, it) }
                .filterNot { ownFunctions.overrides(candidate, it) }
                .forEach { report(cls, kind, candidate, it) }
        }
    }

    /**
     * Obtains the functions declared in the superclasses of the given class
     * below the base class of the [kind], which carry an annotation the kind reads.
     *
     * The functions go from the closest superclass to the most distant one.
     */
    private fun candidates(cls: KSClassDeclaration, kind: HandlerKind) =
        cls.superclasses()
            .takeWhile { it.qualifiedName?.asString() != kind.baseClass.canonicalName }
            .flatMap { it.getDeclaredFunctions() }
            .filter { function -> kind.receptors.any { function.hasAnnotation(it) } }
            .toList()

    /**
     * Reports that the given class inherits the [candidate] annotated with
     * the given [annotation] without overriding it.
     */
    private fun report(
        cls: KSClassDeclaration,
        kind: HandlerKind,
        candidate: KSFunctionDeclaration,
        annotation: Class<out Annotation>
    ) {
        val message = kind.inheritedReceptor(
            method = candidate.reference,
            annotation = annotation,
            handlerClass = cls.diagRef,
            noun = candidate.noun
        )
        logger.error(message, cls)
    }

    /**
     * Tells if one of these functions overrides the given [function]
     * and carries the given [annotation].
     */
    private fun List<KSFunctionDeclaration>.overrides(
        function: KSFunctionDeclaration,
        annotation: Class<out Annotation>
    ): Boolean = any { it.hasAnnotation(annotation) && resolver.overrides(it, function) }
}
