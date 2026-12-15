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

import io.spine.server.event.AbstractEventReactor
import io.spine.server.event.NoReaction
import io.spine.server.event.React

/**
 * An event reactor with a receptor annotation on a static method, which the runtime
 * rejects in the classes deriving from it.
 *
 * The code compiled in the tests sees this class as one of a library. The suppression
 * is not kept in the bytecode, so it does not affect that code.
 *
 * The class is public, since the code compiled in the tests refers to it.
 */
@Suppress("MisplacedReceptorAnnotation", "MisplacedReceptor")
open class StaticReactor : AbstractEventReactor() {

    companion object {

        @JvmStatic
        @React
        fun on(event: NoReaction): NoReaction = event
    }
}
