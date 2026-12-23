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

import io.spine.test.annotation.CustomBeta;
import io.spine.test.annotation.Attempt;
import io.spine.test.annotation.Private;
import io.spine.test.annotation.ServiceProviderInterface;

import java.lang.annotation.Annotation;
import java.lang.reflect.AnnotatedElement;

import static java.lang.String.format;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Assertions for the annotator plugin tests.
 */
public final class Assertions {

    /**
     * Prevents the utility class instantiation.
     */
    private Assertions() {
    }

    public static void assertSpi(AnnotatedElement element) {
        assertAnnotated(element, ServiceProviderInterface.class);
    }

    public static void assertNotSpi(AnnotatedElement element) {
        assertNotAnnotated(element, ServiceProviderInterface.class);
    }

    public static void assertInternal(AnnotatedElement element) {
        assertAnnotated(element, Private.class);
    }

    public static void assertNotInternal(AnnotatedElement element) {
        assertNotAnnotated(element, Private.class);
    }

    public static void assertExperimental(AnnotatedElement element) {
        assertAnnotated(element, Attempt.class);
    }

    public static void assertNotExperimental(AnnotatedElement element) {
        assertNotAnnotated(element, Attempt.class);
    }

    public static void assertBeta(AnnotatedElement element) {
        assertAnnotated(element, CustomBeta.class);
    }

    public static void assertNotBeta(AnnotatedElement element) {
        assertNotAnnotated(element, CustomBeta.class);
    }

    private static void assertAnnotated(AnnotatedElement element,
                                        Class<? extends Annotation> expected) {
        assertTrue(element.isAnnotationPresent(expected),
                   format("%s must be annotated with %s.", element, expected.getSimpleName()));
    }

    private static void assertNotAnnotated(AnnotatedElement element,
                                           Class<? extends Annotation> notExpected) {
        assertFalse(element.isAnnotationPresent(notExpected),
                    format("%s must NOT be annotated with %s.",
                           element,
                           notExpected.getSimpleName()));
    }
}
