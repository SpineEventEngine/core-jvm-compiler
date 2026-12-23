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

package io.spine.tools.core.jvm.gradle

import io.spine.annotation.Beta
import io.spine.annotation.Experimental
import io.spine.annotation.Internal
import io.spine.annotation.SPI
import org.gradle.api.Action
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Nested

/**
 * Settings for annotations exposed by the CoreJvm Compiler in a Gradle project.
 *
 * @see CoreJvmOptions
 */
public abstract class AnnotationSettings {

    @get:Nested
    public abstract val types: AnnotationTypeSettings

    /**
     * The pattern for the names of the classes that to be annotated
     * as [internal][AnnotationTypeSettings.internal].
     */
    public abstract val internalClassPatterns: ListProperty<String>

    /**
     * The pattern for the method names to be annotated
     * as [internal][AnnotationTypeSettings.internal].
     */
    public abstract val internalMethodNames: ListProperty<String>

    /**
     * The action to customize [types].
     */
    public fun types(action: Action<AnnotationTypeSettings>) {
        action.execute(types)
    }
}

/**
 * Type names of Java annotation types used to mark generated code.
 */
@Suppress("LeakingThis") // as advised by Gradle API.
public abstract class AnnotationTypeSettings {

    /**
     * A fully qualified name of a Java annotation type to be used for annotating
     * experimental code elements.
     *
     * The default value is the name of [Experimental] annotation type.
     */
    public abstract val experimental: Property<String>

    /**
     * A fully qualified name of a Java annotation type to be used for annotating
     * beta code elements.
     *
     * The default value is the name of [Beta] annotation type.
     */
    public abstract val beta: Property<String>

    /**
     * A fully qualified name of a Java annotation type to be used for annotating
     * SPI code elements.
     *
     * The default value is the name [SPI] annotation type.
     */
    public abstract val spi: Property<String>

    /**
     * A fully qualified name of a Java annotation type to be used for annotating
     * internal code elements.
     *
     * The default value is the name [Internal] annotation type.
     */
    public abstract val internal: Property<String>

    init {
        experimental.convention<Experimental>()
        beta.convention<Beta>()
        spi.convention<SPI>()
        internal.convention<Internal>()
    }

    private inline fun <reified T: Any> Property<String>.convention() {
        convention(T::class.java.canonicalName)
    }
}
