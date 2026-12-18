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

package io.spine.tools.mc.java.protoc.given;

import com.google.common.truth.Correspondence;
import io.spine.query.EntityColumn;

import java.lang.reflect.Method;

import static com.google.common.truth.Truth.assertThat;

/**
 * A test environment and utilities for {@link io.spine.tools.protoc.ColumnsTest}.
 */
public final class ColumnsTestEnv {

    /**
     * Prevents this test environment utility from an instantiation.
     */
    private ColumnsTestEnv() {
    }

    public static void checkColumnName(EntityColumn<?, ?> column, String expectedName) {
        assertThat(column.name().value()).isEqualTo(expectedName);
    }

    public static void assertDoesNotContainMethod(Class<?> type, String methodNames) {
        var methods = type.getDeclaredMethods();
        assertThat(methods).asList()
                           .comparingElementsUsing(nameCorrespondence())
                           .doesNotContain(methodNames);
    }

    private static Correspondence<Method, String> nameCorrespondence() {
        return Correspondence.from(ColumnsTestEnv::hasName, "has name");
    }

    private static boolean hasName(Method method, String name) {
        return name.equals(method.getName());
    }
}
