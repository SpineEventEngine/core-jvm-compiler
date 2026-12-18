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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import static io.spine.gradle.compiler.Assertions.assertBeta;
import static io.spine.gradle.compiler.Assertions.assertExperimental;
import static io.spine.gradle.compiler.Assertions.assertInternal;
import static io.spine.gradle.compiler.Assertions.assertNotBeta;
import static io.spine.gradle.compiler.Assertions.assertNotExperimental;
import static io.spine.gradle.compiler.Assertions.assertNotInternal;
import static io.spine.gradle.compiler.Assertions.assertNotSpi;
import static io.spine.gradle.compiler.Assertions.assertSpi;

@DisplayName("`ApiAnnotationsPlugin` when applied should")
class AnnotatorPluginTest {

    @Test
    @DisplayName("annotate SPI elements with provided annotation")
    void annotateSpi() {
        assertSpi(SpiMessage.class);
        assertSpi(SpiServiceGrpc.class);
        assertSpi(ImplicitlySpiMessage.class);
        assertSpi(ImplicitlySpiServiceGrpc.class);
    }

    @Test
    @DisplayName("not annotate non-SPI elements")
    void notAnnotateSpi() {
        assertNotSpi(InternalMessage.class);
        assertNotSpi(ImplicitlyInternalMessage.class);
        assertNotSpi(ImplicitlyInternalServiceGrpc.class);
    }

    @Test
    @DisplayName("annotate internal API elements with provided annotation")
    void annotateInternal() throws NoSuchMethodException {
        assertInternal(InternalMessage.class);
        assertInternal(Scaffolding.class.getDeclaredMethod("getHidden"));
        assertInternal(ImplicitlyInternalMessage.class);
    }

    @Test
    @DisplayName("not annotate non-internal API elements")
    void notAnnotateInternal() throws NoSuchMethodException {
        assertNotInternal(SpiMessage.class);
        assertNotInternal(Scaffolding.class.getDeclaredMethod("getExperiment"));
        assertNotInternal(SpiServiceGrpc.class);
        assertNotInternal(ImplicitlySpiMessage.class);
        assertNotInternal(ImplicitlySpiServiceGrpc.class);
    }

    @Test
    @DisplayName("annotate experimental API elements with provided annotation")
    void annotateExperimental() throws NoSuchMethodException {
        assertExperimental(ExperimentalMessage.class);
        assertExperimental(Scaffolding.class.getDeclaredMethod("getExperiment"));
        assertExperimental(ImplicitlyExperimentalMessage.class);
    }

    @Test
    @DisplayName("not annotate non-experimental API elements")
    void notAnnotateExperimental() throws NoSuchMethodException {
        assertNotExperimental(SpiMessage.class);
        assertNotExperimental(Scaffolding.class.getDeclaredMethod("getHidden"));
        assertNotExperimental(SpiServiceGrpc.class);
        assertNotExperimental(ImplicitlySpiMessage.class);
        assertNotExperimental(ImplicitlySpiServiceGrpc.class);
    }

    @Test
    @DisplayName("annotate beta API elements with provided annotation")
    void annotateBeta() throws NoSuchMethodException {
        assertBeta(BetaMessage.class);
        assertBeta(Scaffolding.class.getDeclaredMethod("getLatinLetter"));
        assertBeta(ImplicitlyBetaMessage.class);
    }

    @Test
    @DisplayName("not annotate non-beta API elements")
    void notAnnotateBeta() throws NoSuchMethodException {
        assertNotBeta(ExperimentalMessage.class);
        assertNotBeta(Scaffolding.class.getDeclaredMethod("getHidden"));
        assertNotBeta(ImplicitlyExperimentalMessage.class);
        assertNotBeta(ImplicitlyExperimentalServiceGrpc.class);
    }
}
