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

package io.spine.tools.core.jvm.receptor.given

import io.spine.core.Subscribe
import io.spine.server.event.AbstractEventReactor
import io.spine.server.event.NoReaction
import io.spine.server.event.React

/**
 * An event reactor with receptor annotations on the accessors of its properties, which
 * the runtime rejects in the classes deriving from it.
 *
 * The code compiled in the tests sees this class as one of a library. The suppression
 * is not kept in the bytecode, so it does not affect that code.
 *
 * The class is public, since the code compiled in the tests refers to it.
 */
@Suppress("MisplacedReceptorAnnotation", "MisplacedReceptor", "unused")
open class AccessorReactor : AbstractEventReactor() {

    @get:React
    val last: NoReaction = NoReaction.getDefaultInstance()

    @set:React
    var next: NoReaction = NoReaction.getDefaultInstance()

    @get:React
    @get:Subscribe
    @get:JvmName("ambiguous")
    val both: NoReaction = NoReaction.getDefaultInstance()

    /**
     * A private property with a method for its accessor.
     */
    @get:React
    private val computed: NoReaction
        get() = NoReaction.getDefaultInstance()

    /**
     * A private delegated property, which also has a method for its accessor.
     */
    @get:React
    private val delegated: NoReaction by lazy { NoReaction.getDefaultInstance() }

    /**
     * A private property without a method for its accessor, which the runtime does not see.
     */
    @get:React
    private val hidden: NoReaction = NoReaction.getDefaultInstance()

    /**
     * A property compiled to a field, without a method for its accessor.
     */
    @JvmField
    @get:React
    val field: NoReaction = NoReaction.getDefaultInstance()

    companion object {

        @JvmStatic
        @get:React
        val shared: NoReaction = NoReaction.getDefaultInstance()

        /**
         * A property with an accessor only in the companion object, which is not a handler.
         */
        @get:React
        val own: NoReaction = NoReaction.getDefaultInstance()
    }
}
