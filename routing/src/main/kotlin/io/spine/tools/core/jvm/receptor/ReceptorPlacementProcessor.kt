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
import com.google.devtools.ksp.KspExperimental
import com.google.devtools.ksp.buildApiFeatures
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.KSPropertyDeclaration
import io.spine.core.ContractFor
import io.spine.server.model.DeprecatedResultError
import io.spine.server.model.MisplacedReceptorAnnotationError
import io.spine.server.model.ReceptorRules
import io.spine.server.model.Receptors

/**
 * Reports methods which are marked with receptor annotations, but cannot be receptors
 * of their handler classes, and receptors with wrong signatures.
 *
 * The processor reports the cases that the runtime rejects when it builds the model
 * of a handler class, as far as they are visible in the sources of the compiled module.
 * A handler class derives from a [base class][BaseClass], which supports the receptors
 * with the annotations it lists in [Receptors]: the runtime calls no other receptors
 * of the handler classes.
 *
 * Each error describes the problem with the text provided by the server, and says
 * that the handler class would fail at runtime with [MisplacedReceptorAnnotationError].
 * The cases are:
 *
 *  1. **Several receptor annotations.** A function, or an accessor of a property, is
 *     annotated with more than one of [Receptors.all]. The error is reported
 *     at the function or the accessor.
 *  2. **Unsupported receptor.** A function annotated with one of [Receptors.all]
 *     is declared in a handler class whose base class does not support the annotation.
 *     For example, process managers do not subscribe to events, so a function annotated
 *     with [Subscribe][io.spine.core.Subscribe] in a process manager is never called.
 *     The error is reported at the function, whether its class is abstract or not.
 *  3. **Static receptor.** A static method is annotated with one of [Receptors.all]:
 *     a `static` method of Java, or a Kotlin function annotated with [JvmStatic].
 *     Such a function of a companion object is compiled both to an instance method of
 *     the companion object, and to a static method of the enclosing class. Each of
 *     the methods is checked against the base class of its class, if there is one.
 *     The error is reported at the function.
 *  4. **Property accessor.** An accessor of a Kotlin property is annotated with one of
 *     [Receptors.all] through the `@get:` or `@set:` use-site target.
 *     The error is reported at the accessor. A default accessor of a private property
 *     is skipped, since the Kotlin compiler generates no method for it.
 *  5. **Receptor of an abstract type.** A function of an abstract class or an interface
 *     is annotated with one of [Receptors.all]. A handler class calls only the receptors
 *     it declares itself, so such a function is never called, whether a handler class
 *     overrides it or not. A function of an abstract class in the sources is reported
 *     at the function. A function of an interface, or of a library superclass, is reported
 *     at the concrete class. See [InheritedReceptors].
 *  6. **Inherited receptor.** A concrete handler class inherits a receptor from
 *     a concrete superclass and does not override it with the same annotation.
 *     The error is reported at the class. See [InheritedReceptors].
 *
 * Like the runtime, the processor checks these cases in this order, and reports only
 * the first one that applies to a method.
 *
 * The processor also reports a receptor which returns one of the deprecated signal types,
 * by itself or as a type argument of its return type, such as `Just<Nothing>`.
 * The runtime rejects such a receptor with [DeprecatedResultError], and the error uses
 * the same text. It is reported at the function, and only if the function has no problem
 * of the placement. Otherwise, the runtime rejects the placement before it checks the result.
 *
 * A receptor of a concrete class that passes these checks is checked for its parameters,
 * result, exceptions, and access modifier. See [SignatureCheck].
 * The receptors that pass this check are also checked, together with the other receptors
 * of their class, for argument filters, duplicates, and clashing filters.
 * See [ReceptorScan].
 * A method marked with [ContractFor] and with no receptor annotation is checked only for
 * parameters with default values, which the runtime does not check.
 *
 * An interface has no base class, so a function of an interface annotated with
 * an annotation that the base class of an implementing class does not support, or with
 * several receptor annotations, or with any receptor annotation at all, is reported at
 * the concrete class, together with the inherited receptors.
 *
 * A receptor of a library superclass annotated with an annotation that the base class
 * does not support is left to the runtime: unsupported receptors are checked only
 * among the functions in the sources, and inherited ones only for the annotations
 * that the base class supports.
 *
 * A misplaced receptor annotation is not reported if its function, accessor, or property,
 * a declaration enclosing it, or its file is annotated with `@Suppress` or
 * `@SuppressWarnings` listing [MisplacedReceptorAnnotationError.SUPPRESSION_ID].
 * The same annotation on a class, or on a declaration or file enclosing it, turns off
 * the check of inherited receptors for the class. See [InheritedReceptors] for the details.
 * A wrong signature or contract of a receptor is not reported if the function, the class
 * with its method, a declaration enclosing them, or their file is annotated with
 * [ReceptorRules.SUPPRESSION_ID]. A deprecated result is not reported if the function
 * itself is annotated with [DeprecatedResultError.SUPPRESSION_ID].
 * The runtime has no such suppressions and rejects these receptors anyway, so they allow
 * compiling such receptors for tests only.
 *
 * The check is skipped if [Receptors] is not in the compilation classpath.
 * This is the case for a module that does not depend on the server.
 * Such a module can still use `@Subscribe`, which comes from the `core` artifact.
 */
internal class ReceptorPlacementProcessor(
    private val logger: KSPLogger
) : SymbolProcessor {

    /**
     * Enables all the API features of KSP, which KSP recommends for every processor.
     *
     * The check of the signatures needs context parameters, which are the first
     * parameters of a method. The processor does not read backing fields, so enabling
     * them does not affect it.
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
        if (resolver.classByName(Receptors::class.java.canonicalName) == null) {
            return emptyList()
        }
        checkInheritedReceptors(resolver)
        return checkReceptors(resolver)
    }

    /**
     * Checks the functions and property accessors annotated with receptor annotations.
     *
     * @return the symbols whose declaring classes have unresolved supertypes,
     *  and the receptors with types in their signatures not resolved yet.
     *  KSP passes them again in the next round.
     */
    private fun checkReceptors(resolver: Resolver): List<KSAnnotated> {
        // A symbol with several receptor annotations is checked only once.
        val (checkable, waiting) = Receptors.all
            .flatMap { resolver.getSymbolsWithAnnotation(it.canonicalName) }
            .distinct()
            .partition { it.hasResolvedDeclaringClass() }
        checkable.mapNotNull { it.property }
            .distinctBy { it.identity }
            .forEach { it.checkAccessors(resolver) }
        val scan = ReceptorScan(logger)
        val signatures = SignatureCheck(resolver, logger, scan)
        val functions = checkable.filterIsInstance<KSFunctionDeclaration>()
        val unchecked = functions.filter { it.check(signatures) == Progress.DEFERRED }
        scan.report()
        val deferred = waiting + unchecked
        // A deferred symbol comes back in the next round, so it is checked then.
        resolver.getSymbolsWithAnnotation(ContractFor::class.java.canonicalName)
            .filterIsInstance<KSFunctionDeclaration>()
            .filterNot { it in deferred }
            .forEach(signatures::checkDefaultValues)
        return deferred
    }

    /**
     * Checks the methods of this function marked with receptor annotations in the handler
     * classes that [have them][methodOwners]: the placement of each method,
     * then the result for deprecated types, and then the signature.
     *
     * If the function is to be checked again, nothing is reported, so that the next round
     * does not repeat the errors.
     *
     * Like the runtime, stops at the first of these checks that fails for a method.
     *
     * @param signatures The check of the signatures.
     */
    private fun KSFunctionDeclaration.check(signatures: SignatureCheck): Progress {
        val misplacements = mutableListOf<String>()
        methodOwners.forEach { owner ->
            val base = BaseClass.of(owner.cls) ?: return@forEach
            val message = misplacement(base, owner)
            if (message != null) {
                misplacements += message
            } else if (checkDeclaration(base, owner, signatures) == Progress.DEFERRED) {
                return Progress.DEFERRED
            }
        }
        if (!isSuppressed()) {
            misplacements.forEach { logger.error(it, this) }
        }
        return Progress.DONE
    }

    /**
     * Checks the declaration of the method of this receptor in the given [owner] deriving
     * from the given [base] class: the result for deprecated signal types, and then
     * the signature. The receptor has no problem of the placement.
     *
     * Like the runtime, does not check the signature if the result is deprecated.
     */
    private fun KSFunctionDeclaration.checkDeclaration(
        base: BaseClass,
        owner: MethodOwner,
        signatures: SignatureCheck
    ): Progress = when (checkResult(base, owner)) {
        ResultCheck.PASSED -> signatures.check(
            function = this,
            owner = owner.cls,
            base = base,
            // A function with several receptor annotations fails the check of the placement.
            annotation = receptorAnnotations.single()
        )
        ResultCheck.DEPRECATED -> Progress.DONE
        ResultCheck.UNRESOLVED -> Progress.DEFERRED
    }

    /**
     * Tells if all the supertypes of the classes with the methods of this symbol are resolved.
     *
     * The check of the placement reads nothing but these supertypes. If one of them
     * is not available yet, for example, because another processor generates it
     * in a later round, the check could not tell the base class of the class,
     * so the symbol is deferred.
     *
     * Returns `true` for a symbol that is not a member of a class, as there is nothing
     * to wait for.
     */
    private fun KSAnnotated.hasResolvedDeclaringClass(): Boolean {
        val owners = when (this) {
            is KSFunctionDeclaration -> methodOwners
            else -> property?.accessorMethods.orEmpty().map { it.owner }
        }
        return owners.all { it.cls.hasResolvedSupertypes() }
    }

    /**
     * Describes the first problem with the placement of the method of this function in
     * the given [owner] deriving from the given [base] class, or returns `null` if there
     * is none.
     */
    private fun KSFunctionDeclaration.misplacement(base: BaseClass, owner: MethodOwner): String? {
        val annotations = receptorAnnotations
        val annotation = annotations.first()
        return when {
            annotations.size > 1 -> base.severalAnnotationsError(this, owner = owner.cls)
            !base.supports(annotation) -> base.unsupportedReceptorError(
                function = this,
                annotation = annotation,
                owner = owner.cls
            )
            owner.isStatic -> base.staticReceptorError(this, annotation)
            owner.cls.isAbstractType -> base.abstractTypeReceptorError(
                function = this,
                annotation = annotation,
                supertype = owner.cls
            )
            else -> null
        }
    }

    /**
     * Reports an error if this receptor of the given [owner] deriving from the given [base]
     * class returns one of the deprecated signal types.
     *
     * The result type may refer to a type which is not resolved yet, such as a class that
     * another processor generates in a later round. If the type has no deprecated type
     * but such a type, the check is not conclusive, and the receptor is to be deferred.
     *
     * A suppressed deprecated result is not reported, but the signature is not checked
     * either, as the runtime stops at this error.
     */
    private fun KSFunctionDeclaration.checkResult(
        base: BaseClass,
        owner: MethodOwner
    ): ResultCheck {
        val search = TypeSearch(DeprecatedResultError.replacements.keys)
        val deprecated = returnType?.resolve()?.let(search::find)
        if (deprecated != null && !isDeprecatedResultSuppressed()) {
            val message = base.deprecatedResultError(
                function = this,
                type = deprecated,
                owner = owner.cls
            )
            logger.error(message, this)
        }
        return when {
            deprecated != null -> ResultCheck.DEPRECATED
            search.metUnresolved -> ResultCheck.UNRESOLVED
            else -> ResultCheck.PASSED
        }
    }

    /**
     * Reports the accessors of this property marked with receptor annotations,
     * if the property is declared in a handler class.
     *
     * An accessor of a property of a companion object annotated with [JvmStatic], by itself
     * or together with the property, has an instance method in the companion object and
     * a static one in the enclosing class. Each of them is checked in its class.
     *
     * The name of the method of an accessor comes from [Resolver.getJvmName], which
     * KSP marks as experimental. It applies the rules of the Kotlin compiler, such as
     * the names of the accessors of an `is`-prefixed property and [JvmName], which
     * would otherwise have to be repeated here.
     */
    @OptIn(KspExperimental::class) // For `Resolver.getJvmName`.
    private fun KSPropertyDeclaration.checkAccessors(resolver: Resolver) {
        accessorMethods
            .filter { it.isGenerated && it.declaration.receptorAnnotations.isNotEmpty() }
            .filterNot { it.declaration.isSuppressed() }
            .forEach { accessor ->
                val base = BaseClass.of(accessor.owner.cls) ?: return@forEach
                val jvmName = resolver.getJvmName(accessor.declaration)
                    ?: accessor.kind.defaultJvmName(simpleName.asString())
                logger.error(accessor.misplacement(base, jvmName), accessor.declaration)
            }
    }

    /**
     * Describes the first problem with this accessor, marked with receptor annotations,
     * in a class deriving from the given [base] class.
     */
    private fun AccessorMethod.misplacement(base: BaseClass, jvmName: String): String {
        val annotations = declaration.receptorAnnotations
        val annotation = annotations.first()
        return when {
            annotations.size > 1 -> base.severalAnnotationsError(this, jvmName)
            !base.supports(annotation) -> base.unsupportedAccessorError(
                accessor = this,
                jvmName = jvmName,
                annotation = annotation
            )
            owner.isStatic -> base.staticAccessorError(
                accessor = this,
                jvmName = jvmName,
                annotation = annotation
            )
            else -> base.accessorReceptorError(accessor = this, annotation = annotation)
        }
    }

    /**
     * Checks the concrete classes of the files new in this round, and those
     * pending since the previous round, for inherited receptors.
     *
     * A class with unresolved supertypes is left pending until the next round.
     */
    private fun checkInheritedReceptors(resolver: Resolver) {
        val pending = pendingClasses.mapNotNull { resolver.classByName(it) }
        val (ready, waiting) = (resolver.newConcreteClasses() + pending)
            .partition { it.hasResolvedSupertypes() }
        pendingClasses = waiting.mapNotNull { it.fullName }
        val inheritedReceptors = InheritedReceptors(resolver, logger)
        ready.forEach { cls ->
            BaseClass.of(cls)?.let { base -> inheritedReceptors.check(cls, base) }
        }
    }
}

/**
 * The outcome of checking the result type of a receptor for deprecated signal types.
 */
private enum class ResultCheck {

    /**
     * The type has no deprecated signal types.
     */
    PASSED,

    /**
     * The type has a deprecated signal type, which is reported.
     */
    DEPRECATED,

    /**
     * The type refers to a type that is not resolved yet, so the check is not conclusive.
     */
    UNRESOLVED
}
