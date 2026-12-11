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

/**
 * Tells if a receptor is checked in the current round of the processing.
 *
 * The problems a check finds are reported at once, so the progress says nothing
 * about them.
 */
internal enum class Progress {

    /**
     * The receptor is checked, and its problems, if any, are reported.
     */
    DONE,

    /**
     * A type in the signature of the receptor is not resolved yet, so the receptor
     * is to be checked again in the next round.
     */
    DEFERRED
}
