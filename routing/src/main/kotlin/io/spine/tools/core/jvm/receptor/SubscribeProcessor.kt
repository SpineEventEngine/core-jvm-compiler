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
import com.google.devtools.ksp.getAllSuperTypes
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.KSType
import io.spine.core.Subscribe
import io.spine.server.aggregate.Aggregate
import io.spine.server.event.React
import io.spine.server.procman.ProcessManager
import io.spine.string.simply
import io.spine.tools.core.jvm.ksp.processor.diagRef
import io.spine.tools.core.jvm.ksp.processor.msg
import kotlin.reflect.KClass

/**
 * Reports an error for each function annotated with [Subscribe] that is declared
 * in a class derived from [ProcessManager] or [Aggregate].
 *
 * Process managers and aggregates do not subscribe to events. The runtime does not
 * look for subscriber methods in their classes, so such a function would never be
 * called. Process managers and aggregates handle events with functions annotated
 * with [React] instead.
 *
 * The check is skipped if these classes are not in the compilation classpath,
 * since [Subscribe] comes from the `core` artifact, which does not depend on the server.
 */
internal class SubscribeProcessor(
    private val logger: KSPLogger
) : SymbolProcessor {

    /**
     * Enables all the API features of KSP, which KSP recommends for every processor.
     *
     * The check reads only the supertypes of the classes declaring the annotated
     * functions, so none of these features affects it.
     */
    override val apiFeatures: ApiFeatures = buildApiFeatures {
        enableBackingFields = true
        enableContextParameters = true
    }

    override fun process(resolver: Resolver): List<KSAnnotated> {
        val kinds = NonSubscribing.entries
            .mapNotNull { kind -> resolver.starProjectedType(kind.baseClass)?.let { kind to it } }
            .toMap()
        if (kinds.isEmpty()) {
            return emptyList()
        }
        val (checkable, deferred) = resolver.getSymbolsWithAnnotation(subscribeName)
            .partition { it.hasResolvedDeclaringClass() }
        checkable.filterIsInstance<KSFunctionDeclaration>()
            .forEach { it.checkDeclaringClass(kinds) }
        return deferred
    }

    /**
     * Tells if all the supertypes of the class declaring this function are resolved.
     *
     * The check reads nothing but these supertypes. If one of them is not available yet,
     * for example, because another processor generates it in a later round, the check
     * could not tell a process manager or an aggregate from another class,
     * so the function is deferred.
     *
     * Returns `true` for a symbol that is not a member function, as there is nothing
     * to wait for.
     */
    private fun KSAnnotated.hasResolvedDeclaringClass(): Boolean {
        val function = this as? KSFunctionDeclaration
        val declaringClass = function?.parentDeclaration as? KSClassDeclaration
            ?: return true
        return declaringClass.getAllSuperTypes().none { it.isError }
    }

    /**
     * Reports an error if this function is declared in a class assignable to
     * one of the types of the given [kinds].
     */
    private fun KSFunctionDeclaration.checkDeclaringClass(kinds: Map<NonSubscribing, KSType>) {
        val declaringClass = parentDeclaration as? KSClassDeclaration ?: return
        val classType = declaringClass.asStarProjectedType()
        val kind = kinds.entries
            .firstOrNull { (_, baseType) -> baseType.isAssignableFrom(classType) }
            ?.key
            ?: return
        val functionKind = msg("function", "method")
        logger.error(
            "The $diagRef annotated with $subscribeRef is declared in the ${kind.noun}" +
                    " class ${declaringClass.diagRef}. ${kind.plural} do not subscribe" +
                    " to events, so the $functionKind would never be called." +
                    " Please use $reactRef to handle events in ${kind.withArticle}.",
            this
        )
    }

    /**
     * The kinds of entities whose classes the runtime never scans for subscriber methods.
     *
     * @property baseClass The class from which the entities of the kind are derived.
     * @property noun The name of the kind in diagnostic messages.
     * @property plural The plural name of the kind, which starts a sentence.
     * @property withArticle The name of the kind with the indefinite article.
     */
    private enum class NonSubscribing(
        val baseClass: KClass<*>,
        val noun: String,
        val plural: String,
        val withArticle: String
    ) {
        PROCESS_MANAGER(
            ProcessManager::class, "process manager", "Process managers", "a process manager"
        ),
        AGGREGATE(
            Aggregate::class, "aggregate", "Aggregates", "an aggregate"
        )
    }

    private companion object {

        /**
         * The name of the [Subscribe] annotation to look for.
         */
        private val subscribeName: String = Subscribe::class.java.name

        /**
         * The reference to the [Subscribe] annotation for diagnostic messages.
         */
        private val subscribeRef: String = "`@${simply<Subscribe>()}`"

        /**
         * The reference to the [React] annotation for diagnostic messages.
         */
        private val reactRef: String = "`@${simply<React>()}`"

        /**
         * Obtains the star-projected type of the given class, or `null` if
         * the class is not in the compilation classpath.
         */
        private fun Resolver.starProjectedType(cls: KClass<*>): KSType? {
            val name = getKSNameFromString(cls.java.name)
            return getClassDeclarationByName(name)?.asStarProjectedType()
        }
    }
}
