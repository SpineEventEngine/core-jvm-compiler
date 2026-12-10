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

import io.spine.server.model.Receptors
import io.spine.server.model.severalReceptorAnnotations

/**
 * Calls the function added to the server last among those that the check of receptors uses.
 *
 * The call fails with a [LinkageError] if the server in the classpath of KSP processors
 * is older than the function. When the check starts using a newer function of the server,
 * this function should call it instead.
 *
 * The function is declared in its own file, so that [ReceptorPlacementProcessorProvider]
 * does not refer to the types of the server model.
 */
internal fun callLatestServerApi() {
    severalReceptorAnnotations(method = "`probe()`", annotations = Receptors.all)
}
