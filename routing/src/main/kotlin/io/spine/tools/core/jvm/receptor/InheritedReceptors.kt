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
import com.google.devtools.ksp.symbol.ClassKind.INTERFACE
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import io.spine.server.model.MisplacedReceptorAnnotationError

/**
 * Reports the receptors that a concrete handler class inherits from its supertypes
 * without overriding them, and the members of the supertypes that cannot be receptors.
 *
 * The supertypes are the superclasses of the class below its [base class][BaseClass],
 * and the interfaces implemented by the class or by these superclasses, directly or
 * through superinterfaces. The interfaces implemented only by the base class
 * or by its ancestors are not checked.
 *
 * The runtime collects the receptors of a handler class only among the methods
 * declared in the class itself. A receptor declared in a concrete superclass is accepted
 * only if the class overrides it with the same annotation. A private or static method
 * cannot be overridden, so it is always reported.
 *
 * A receptor declared in an abstract class or an interface is never accepted, whether
 * the class overrides it or not. A function of an abstract class in the sources is
 * reported at the function, so here it is skipped. A function of an interface, or of
 * an abstract class of a library, is reported at the class.
 *
 * A static function or an accessor of a property is never accepted either, whether the class
 * overrides the property or not. Static functions and accessors declared in a superclass in
 * the sources are reported where they are declared, so here they are skipped. Those declared
 * in an interface or a library superclass are reported at the class. This includes
 * the members of companion objects annotated with [JvmStatic], which are compiled to static
 * methods of the supertype.
 *
 * As in Java, a function overrides a method also through another override of it.
 * For example, a class of another package cannot override a package-private method
 * directly, but it overrides the method by overriding a `public` override of it
 * declared in the package of the method.
 *
 * A supertype declares the contract of a receptor for its descendants with
 * [ContractFor][io.spine.core.ContractFor]. It is not a receptor annotation,
 * so a method that carries only `@ContractFor` is not reported.
 *
 * If a method overridden in the supertypes carries the same receptor annotation
 * in several of its declarations, only the most derived of them is reported.
 *
 * An interface has no base class, so a function of an interface, or an accessor of
 * its property, annotated with a receptor annotation that the base class of the class does
 * not support, or with several receptor annotations, is reported here too, rather than where
 * it is declared. So is a function or an accessor of a library superclass with several
 * receptor annotations. A member of a library superclass with a single annotation that
 * the base class does not support is left to the runtime.
 *
 * A function with several receptor annotations is reported only as such, even if the class
 * overrides it.
 *
 * All the errors are reported at the class.
 *
 * The class is not checked if it, a declaration enclosing it, or its file is annotated
 * with `@Suppress` or `@SuppressWarnings` listing
 * [MisplacedReceptorAnnotationError.SUPPRESSION_ID].
 * A function of a supertype, or an accessor of its property, is not reported if it,
 * a declaration enclosing it, or its file carries such an annotation. A function still hides
 * the declarations it overrides, so they are not reported either.
 * The annotations are not kept in class files, so the ones put in the code of a library
 * have no effect.
 *
 * @param resolver The resolver of the current round, which tells if a function
 *  overrides another one, and gives the names of the methods of accessors.
 * @param logger The logger to report errors to.
 */
internal class InheritedReceptors(
    private val resolver: Resolver,
    private val logger: KSPLogger
) {

    /**
     * Reports the receptors that the given class deriving from the given [base] class
     * inherits without overriding, the receptors of the interfaces and library abstract
     * classes it derives from, and the functions of the interfaces it implements
     * annotated with a receptor annotation that the base class does not support.
     * Also reports the functions of the supertypes with several receptor annotations,
     * and the static functions and property accessors with receptor annotations, unless
     * they are reported where they are declared.
     */
    fun check(cls: KSClassDeclaration, base: BaseClass) {
        if (cls.isSuppressed()) {
            return
        }
        val superclasses = cls.superclasses()
            .takeWhile { it.fullName != base.cls.canonicalName }
            .toList()
        val interfaces = (listOf(cls) + superclasses).interfaces()
        checkSeveral(cls = cls, base = base, supertypes = superclasses + interfaces)
        checkUnsupported(cls = cls, base = base, interfaces = interfaces)
        checkInherited(cls = cls, base = base, supertypes = superclasses + interfaces)
        checkAccessors(cls = cls, base = base, supertypes = superclasses + interfaces)
    }

    /**
     * Reports the functions of the given supertypes with several receptor annotations.
     *
     * A function of a superclass declared in the sources is reported at the function itself,
     * so it is skipped.
     */
    private fun checkSeveral(
        cls: KSClassDeclaration,
        base: BaseClass,
        supertypes: List<KSClassDeclaration>
    ) {
        supertypes
            .filter { it.isReportedAtHandler }
            .flatMap { it.methodFunctions() }
            .filter { it.receptorAnnotations.size > 1 }
            .filterNot { it.isSuppressed() }
            .forEach { function ->
                val message = base.severalAnnotationsError(function, handlerClass = cls)
                logger.error(message, cls)
            }
    }

    /**
     * Reports the functions of the given interfaces annotated with a receptor annotation
     * that the [base] class does not support.
     */
    private fun checkUnsupported(
        cls: KSClassDeclaration,
        base: BaseClass,
        interfaces: List<KSClassDeclaration>
    ) {
        interfaces
            .flatMap { it.methodFunctions() }
            .filterNot { it.isSuppressed() }
            .forEach { function ->
                val annotation = function.receptorAnnotations.singleOrNull()
                if (annotation != null && !base.supports(annotation)) {
                    val message = base.unsupportedReceptorError(
                        function = function,
                        annotation = annotation,
                        handlerClass = cls
                    )
                    logger.error(message, cls)
                }
            }
    }

    /**
     * Reports the functions of the given supertypes that carry an annotation
     * the [base] class supports: those of abstract supertypes, and those of concrete
     * superclasses that the class does not override with the same annotation.
     *
     * A suppressed function, or one with several receptor annotations, is not reported,
     * but it still hides the functions it overrides.
     */
    private fun checkInherited(
        cls: KSClassDeclaration,
        base: BaseClass,
        supertypes: List<KSClassDeclaration>
    ) {
        val receptors = base.receptors
        val ownFunctions = cls.getDeclaredFunctions().toList()
        val inherited = supertypes.flatMap { it.methodFunctions() }
        val (statics, candidates) = inherited
            .filter { function -> receptors.any { function.hasAnnotation(it) } }
            .partition { it.isStatic }
        reportStatic(cls = cls, base = base, statics = statics)
        candidates.filterNot { it.isSuppressed() }.forEach { candidate ->
            val annotation = candidate.receptorAnnotations.singleOrNull() ?: return@forEach
            val supertype = candidate.parentDeclaration as? KSClassDeclaration
            if (supertype != null && supertype.isAbstractType) {
                reportAbstract(
                    cls = cls,
                    base = base,
                    candidate = candidate,
                    annotation = annotation,
                    supertype = supertype
                )
                return@forEach
            }
            val overriding = candidates.filter { it !== candidate } + ownFunctions
            val overridden = overriding.anyOverrides(
                function = candidate,
                annotation = annotation,
                inherited = inherited
            )
            if (!overridden) {
                reportInherited(
                    cls = cls,
                    base = base,
                    candidate = candidate,
                    annotation = annotation
                )
            }
        }
    }

    /**
     * Reports the static functions of interfaces and library superclasses among the given
     * ones, annotated with a receptor annotation that the [base] class supports.
     *
     * The functions with several receptor annotations are skipped, as they are reported
     * as such.
     *
     * A static function is not inherited, so it is not an inherited receptor. A static
     * function of a superclass in the sources is reported at the function itself.
     * The static functions of an interface or a library superclass, including those of
     * its companion object, are reported at the class.
     */
    private fun reportStatic(
        cls: KSClassDeclaration,
        base: BaseClass,
        statics: List<KSFunctionDeclaration>
    ) {
        statics
            .filter { it.modelClass?.isReportedAtHandler == true }
            .filterNot { it.isSuppressed() }
            .forEach { function ->
                function.receptorAnnotations.singleOrNull()?.let { annotation ->
                    val message = base.staticReceptorError(
                        function = function,
                        annotation = annotation,
                        handlerClass = cls
                    )
                    logger.error(message, cls)
                }
            }
    }

    /**
     * Reports that the given abstract [supertype] of the class declares the [candidate]
     * annotated with the given [annotation], whether the class overrides it or not.
     *
     * A function of an abstract class in the sources is reported at the function itself,
     * so it is skipped. A function of an interface, or of an abstract class of a library,
     * is reported at the class.
     */
    private fun reportAbstract(
        cls: KSClassDeclaration,
        base: BaseClass,
        candidate: KSFunctionDeclaration,
        annotation: Class<out Annotation>,
        supertype: KSClassDeclaration
    ) {
        if (supertype.isReportedAtHandler) {
            val message = base.abstractTypeReceptorError(
                function = candidate,
                annotation = annotation,
                supertype = supertype,
                handlerClass = cls
            )
            logger.error(message, cls)
        }
    }

    /**
     * Reports that the given class inherits the [candidate] annotated with
     * the given [annotation] without overriding it.
     */
    private fun reportInherited(
        cls: KSClassDeclaration,
        base: BaseClass,
        candidate: KSFunctionDeclaration,
        annotation: Class<out Annotation>
    ) {
        val message = base.inheritedReceptorError(
            function = candidate,
            annotation = annotation,
            handlerClass = cls
        )
        logger.error(message, cls)
    }

    /**
     * Reports the property accessors of the given supertypes marked with receptor annotations.
     *
     * An accessor cannot be a receptor, so it is reported whether the class overrides
     * its property or not. An accessor of a superclass in the sources is reported
     * at the accessor itself, so it is skipped.
     *
     * An accessor of a library superclass with a single annotation that the [base] class
     * does not support is left to the runtime, as a function is.
     */
    private fun checkAccessors(
        cls: KSClassDeclaration,
        base: BaseClass,
        supertypes: List<KSClassDeclaration>
    ) {
        supertypes
            .filter { it.isReportedAtHandler }
            .flatMap { it.methodAccessors() }
            .filter { it.isMarkedAsReceptor }
            .filterNot { it.declaration.isSuppressed() }
            .filterNot { it.isLeftToRuntime(base) }
            .forEach { accessor ->
                val message = accessor.misplacement(
                    base = base,
                    resolver = resolver,
                    handlerClass = cls
                )
                logger.error(message, cls)
            }
    }

    /**
     * Tells if one of these functions carries the given [annotation] and overrides
     * the given [function], directly or through the [inherited] functions.
     */
    private fun List<KSFunctionDeclaration>.anyOverrides(
        function: KSFunctionDeclaration,
        annotation: Class<out Annotation>,
        inherited: List<KSFunctionDeclaration>
    ): Boolean = any { it.hasAnnotation(annotation) && it.overrides(function, inherited) }

    /**
     * Tells if this function overrides the given [function], directly or through
     * one of the [inherited] functions.
     *
     * The resolver follows the overrides through other functions too, but it does not count
     * an override of a function that is not visible from this one, such as a package-private
     * method of another package. Java counts such an override if it goes through another
     * override, for example, a `public` one declared in the package of the method. So this
     * function also follows the chain of overrides among the inherited functions with
     * the same name.
     *
     * Each of the inherited functions is explored once, since whether it overrides
     * the given function does not depend on the path to it. The functions explored
     * so far are kept in [explored].
     */
    private fun KSFunctionDeclaration.overrides(
        function: KSFunctionDeclaration,
        inherited: List<KSFunctionDeclaration>,
        explored: MutableSet<KSFunctionDeclaration> = mutableSetOf()
    ): Boolean =
        resolver.overrides(this, function) || inherited.any { between ->
            between !== this && between !== function &&
                    between.simpleName.asString() == function.simpleName.asString() &&
                    resolver.overrides(this, between) &&
                    explored.add(between) &&
                    between.overrides(function, inherited, explored)
        }
}

/**
 * Tells if the misplaced receptors that this supertype of a handler class declares
 * are reported at the handler class, rather than where they are declared.
 *
 * It is so for an interface, which has no [base class][BaseClass] to check its members
 * against, and for a class of a library, whose members the processor does not visit.
 */
private val KSClassDeclaration.isReportedAtHandler: Boolean
    get() = classKind == INTERFACE || !isInSources

/**
 * Tells if this accessor, declared in a supertype [reported][isReportedAtHandler] at
 * the handler class, is a member of a library superclass with a single receptor annotation
 * that the given [base] class does not support.
 */
private fun AccessorMethod.isLeftToRuntime(base: BaseClass): Boolean {
    val annotation = declaration.receptorAnnotations.singleOrNull()
    return owner.cls.classKind != INTERFACE && annotation != null && !base.supports(annotation)
}
