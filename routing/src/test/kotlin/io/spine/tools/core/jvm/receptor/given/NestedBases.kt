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

import io.spine.server.event.React
import io.spine.server.model.Receptors

/**
 * Holds a base class of handler classes nested in another class.
 *
 * The binary name of a nested class differs from its qualified name, so the tests
 * use this base class to check that the processor loads base classes by the binary name.
 *
 * The declarations are public, since the code compiled in the tests refers to them.
 */
object NestedBases {

    /**
     * The base class of the handler classes that react to events and handle nothing else.
     */
    @Receptors(React::class)
    abstract class StatusReactor
}
