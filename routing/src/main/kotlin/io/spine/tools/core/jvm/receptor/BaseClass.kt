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

import com.google.devtools.ksp.symbol.KSClassDeclaration
import io.spine.server.model.Receptors

/**
 * A class that declares [Receptors], from which handler classes derive.
 *
 * The base class of a handler class is the nearest class among the handler class and
 * its superclasses that declares [Receptors]. The base classes come from the server
 * library, so the base class is loaded from the classpath of the processor.
 * The loaded class tells which receptors the handler classes call, and it is passed
 * to the texts of the errors.
 *
 * @property cls The base class, loaded from the classpath of the processor.
 * @property receptors The annotations of the receptors that the classes deriving
 *  from the base class call.
 */
internal class BaseClass private constructor(
    val cls: Class<*>,
    val receptors: List<Class<out Annotation>>
) {

    /**
     * Tells if this base class supports receptors with the given annotation.
     *
     * The runtime calls such receptors of the classes deriving from this base class,
     * and never calls the receptors with an annotation that the base class
     * does not support.
     */
    fun supports(annotation: Class<out Annotation>): Boolean = annotation in receptors

    companion object {

        /**
         * Obtains the base class of the given class, or `null` if the class
         * is not a handler class.
         *
         * Like the runtime, looks only at the annotations that the classes declare,
         * not at the ones they inherit.
         *
         * The base class is loaded by its binary name, without initializing it.
         * If the processor cannot load it, or the loaded class does not declare
         * [Receptors], `null` is returned too. This is the case for a class declared
         * in the compiled sources, for a base class that the version of the server
         * used by the processor does not have, or for one that derives from a class
         * missing from the classpath of the processor.
         */
        fun of(cls: KSClassDeclaration): BaseClass? {
            val declaring = (sequenceOf(cls) + cls.superclasses())
                .firstOrNull { it.hasAnnotation(Receptors::class.java) }
            val name = declaring?.binaryName ?: return null
            return load(name)
        }

        /**
         * Obtains the binary name of this class, which [Class.forName] takes,
         * or `null` if the class has no qualified name.
         *
         * Unlike the qualified name, the binary name separates a nested class
         * from its enclosing class with `$`.
         */
        private val KSClassDeclaration.binaryName: String?
            get() {
                val qualified = qualifiedName?.asString() ?: return null
                val pkg = packageName.asString()
                val prefix = if (pkg.isEmpty()) "" else "$pkg."
                return prefix + qualified.removePrefix(prefix).replace('.', '$')
            }

        /**
         * Loads the base class with the given name from the classpath of the processor,
         * or returns `null` if there is no such base class there.
         */
        private fun load(name: String): BaseClass? {
            val cls = loadClass(name) ?: return null
            return cls.getDeclaredAnnotation(Receptors::class.java)?.let { receptors ->
                BaseClass(cls = cls, receptors = receptors.value.map { it.java })
            }
        }

        /**
         * Loads the class with the given name from the classpath of the processor,
         * without initializing it, or returns `null` if there is no such class there
         * or loading it fails with a [LinkageError].
         *
         * Loading a class, even without initializing it, loads its supertypes too.
         * If one of them is missing, loading fails with [NoClassDefFoundError],
         * which is a [LinkageError].
         */
        private fun loadClass(name: String): Class<*>? =
            try {
                Class.forName(name, false, Receptors::class.java.classLoader)
            } catch (ignored: ClassNotFoundException) {
                null
            } catch (ignored: LinkageError) {
                null
            }
    }
}
