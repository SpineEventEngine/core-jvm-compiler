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

import com.google.devtools.ksp.ApiFeatures
import com.google.devtools.ksp.buildApiFeatures
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import io.spine.server.model.HandlerKind

/**
 * Reports receptors that the runtime would never call because of where they are declared.
 *
 * The processor reports the cases that the runtime rejects when it builds the model
 * of a handler class, as far as they are visible in the sources of the compiled module.
 * Each error describes the problem with the text provided by [HandlerKind], and tells
 * that the handler class would fail at runtime with
 * [MisplacedReceptorError][io.spine.server.model.MisplacedReceptorError].
 * The cases are:
 *
 *  1. A function annotated with one of [HandlerKind.receptorAnnotations] is declared
 *     in a class of a kind whose [receptors][HandlerKind.receptors] do not include
 *     the annotation.
 *     For example, process managers do not subscribe to events, so a function annotated
 *     with [Subscribe][io.spine.core.Subscribe] in a process manager is never called.
 *     The error is reported at the function, whether its class is abstract or not.
 *  2. A concrete class of a kind inherits a receptor from a superclass or an interface
 *     and does not override it with the same annotation. The error is reported
 *     at the class. See [InheritedReceptors].
 *
 * An interface has no kind of its own, so a function of an interface annotated with
 * an annotation that the kind of an implementing class does not read is reported
 * at the concrete class, together with the second case.
 *
 * A receptor of a library superclass annotated with an annotation that the kind
 * does not read is left to the runtime: the first case covers only the functions
 * in the sources, and the second only the annotations that the kind reads.
 *
 * A function is not reported if it, a declaration enclosing it, or its file is annotated
 * with `@Suppress` or `@SuppressWarnings` listing [HandlerKind.SUPPRESSION_ID].
 * Such an annotation on a class, or on a declaration or file enclosing it, turns off
 * the second case for the class. See [InheritedReceptors] for the details.
 *
 * The check is skipped if the base classes of the kinds are not in the compilation
 * classpath. This is the case for a module that does not depend on the server.
 * Such a module can still use `@Subscribe`, which comes from the `core` artifact.
 */
internal class ReceptorPlacementProcessor(
    private val logger: KSPLogger
) : SymbolProcessor {

    /**
     * Enables all the API features of KSP, which KSP recommends for every processor.
     *
     * The check reads the supertypes of classes and the annotations of their
     * functions, so neither of these features affects it.
     */
    override val apiFeatures: ApiFeatures = buildApiFeatures {
        enableBackingFields = true
        enableContextParameters = true
    }

    /**
     * The qualified names of the concrete classes to check for inherited receptors
     * once their supertypes are resolved, in one of the next rounds.
     *
     * The names are kept instead of the declarations, since KSP symbols are valid
     * only within the round that produced them.
     */
    private var pendingClasses: List<String> = emptyList()

    override fun process(resolver: Resolver): List<KSAnnotated> {
        val kinds = HandlerKinds.resolve(resolver) ?: return emptyList()
        checkInheritedReceptors(resolver, kinds)
        return checkUnreadReceptors(resolver, kinds)
    }

    /**
     * Reports the functions annotated with a receptor annotation that the kind
     * of their declaring class does not read.
     *
     * @return the functions whose declaring classes have unresolved supertypes.
     *  KSP passes them again in the next round.
     */
    private fun checkUnreadReceptors(
        resolver: Resolver,
        kinds: HandlerKinds
    ): List<KSAnnotated> {
        // A function with several receptor annotations is deferred only once.
        val deferred = mutableSetOf<KSAnnotated>()
        for (annotation in HandlerKind.receptorAnnotations) {
            val (checkable, waiting) = resolver
                .getSymbolsWithAnnotation(annotation.canonicalName)
                .partition { it.hasResolvedDeclaringClass() }
            checkable.filterIsInstance<KSFunctionDeclaration>()
                .forEach { it.checkReadBy(annotation, kinds) }
            deferred += waiting
        }
        return deferred.toList()
    }

    /**
     * Tells if all the supertypes of the class declaring this function are resolved.
     *
     * The check of a function reads nothing but these supertypes. If one of them
     * is not available yet, for example, because another processor generates it
     * in a later round, the check could not tell the kind of the class,
     * so the function is deferred.
     *
     * Returns `true` for a symbol that is not a member function, as there is nothing
     * to wait for.
     */
    private fun KSAnnotated.hasResolvedDeclaringClass(): Boolean {
        val function = this as? KSFunctionDeclaration
        val declaringClass = function?.parentDeclaration as? KSClassDeclaration
            ?: return true
        return declaringClass.hasResolvedSupertypes()
    }

    /**
     * Reports an error if this function, annotated with the given [annotation],
     * is declared in a class of a kind that does not read the annotation.
     */
    private fun KSFunctionDeclaration.checkReadBy(
        annotation: Class<out Annotation>,
        kinds: HandlerKinds
    ) {
        val kind = (parentDeclaration as? KSClassDeclaration)?.let(kinds::of)
        if (kind != null && !kind.reads(annotation) && !isSuppressed()) {
            val message = kind.unreadReceptorError(
                method = reference,
                annotation = annotation,
                noun = noun
            )
            logger.error(message, this)
        }
    }

    /**
     * Checks the concrete classes of the files new in this round, and those
     * pending since the previous round, for inherited receptors.
     *
     * A class with unresolved supertypes is left pending until the next round.
     */
    private fun checkInheritedReceptors(resolver: Resolver, kinds: HandlerKinds) {
        val pending = pendingClasses.mapNotNull { resolver.classByName(it) }
        val (ready, waiting) = (resolver.newConcreteClasses() + pending)
            .partition { it.hasResolvedSupertypes() }
        pendingClasses = waiting.mapNotNull { it.qualifiedName?.asString() }
        val inheritedReceptors = InheritedReceptors(resolver, logger)
        ready.forEach { cls ->
            kinds.of(cls)?.let { kind -> inheritedReceptors.check(cls, kind) }
        }
    }
}
