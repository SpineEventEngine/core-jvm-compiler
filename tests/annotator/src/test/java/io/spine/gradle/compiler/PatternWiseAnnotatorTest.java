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

package io.spine.gradle.compiler;

import io.spine.test.annotator.complex.Matter;
import io.spine.test.annotator.complex.Energy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import static io.spine.gradle.compiler.Assertions.assertInternal;
import static io.spine.gradle.compiler.Assertions.assertNotInternal;

@DisplayName("`ApiAnnotationsPlugin` should pick up `internalClassPatterns` and")
class PatternWiseAnnotatorTest {

    /**
     * Tests that top level classes are annotated by regex on the class or interface names.
     *
     * <p>These are the settings from the build file that tune it:
     * <pre>
     * internalClassPatterns.addAll(listOf(
     *     ".*OrBuilder", // Classes ending with `OrBuilder`.
     *     ".*Proto",     // Classes ending with `Proto`.
     *     // ...
     * ))
     * </pre>
     */
    @Test
    @DisplayName("mark top-level classes")
    void markSpecifiedClasses() {
        assertInternal(ScaffoldingOrBuilder.class);
        assertInternal(BetaAllProto.class);
    }

    @Test
    @DisplayName("take package name into account")
    void takePackageIntoAccount() {
        assertInternal(Matter.class);
        assertInternal(Energy.class);
    }

    @Test
    @DisplayName("do not annotate nested classes")
    void notAnnotateNested() {
        assertNotInternal(Matter.Body.Molecule.class);
        assertNotInternal(Matter.Body.Molecule.Atom.class);
        assertNotInternal(Matter.Field.class);
        assertNotInternal(Energy.BrightSide.class);
        assertNotInternal(Energy.DarkSide.class);
    }
}
