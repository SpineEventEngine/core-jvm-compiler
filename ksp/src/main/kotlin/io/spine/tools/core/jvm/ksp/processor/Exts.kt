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

package io.spine.tools.core.jvm.ksp.processor

import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.symbol.KSType
import kotlin.reflect.KClass

/**
 * Converts this class into [KSType] using the given resolver.
 */
public fun KClass<*>.toType(resolver: Resolver): KSType {
    val name = resolver.getKSNameFromString(qualifiedName!!)
    val classDecl = resolver.getClassDeclarationByName(name)
    // This is a reminder to add corresponding JAR to `KotlinCompilation` in tests.
    check(classDecl != null) {
        "Unable to find the declaration of `$qualifiedName!!`." +
                " Make sure the class is in the compilation classpath."
    }
    val type = classDecl.asStarProjectedType()
    return type
}

/**
 * Converts this class into [KSType] using the given resolver.
 */
public fun Class<*>.toType(resolver: Resolver): KSType = kotlin.toType(resolver)

/**
 * Tells if this type has the same qualified name as the given one.
 */
public fun KSType.isSame(other: KSType): Boolean =
    declaration.qualifiedName?.asString() == other.declaration.qualifiedName?.asString()
