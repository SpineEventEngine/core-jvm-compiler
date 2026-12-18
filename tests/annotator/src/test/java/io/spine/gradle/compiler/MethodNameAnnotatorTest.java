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

import com.google.protobuf.ExtensionRegistryLite;
import com.google.protobuf.Message;
import io.spine.test.annotator.Diverse;
import io.spine.test.annotator.Region;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.ByteBuffer;

import static io.spine.gradle.compiler.Assertions.assertInternal;
import static io.spine.gradle.compiler.Assertions.assertNotInternal;

@DisplayName("`ApiAnnotationsPlugin` should pick up `internalMethodNames` and")
class MethodNameAnnotatorTest {

    @SuppressWarnings("DuplicateStringLiteralInspection") // Clashes with usages in codegen.
    @Test
    @DisplayName("annotate mentioned methods")
    void annotateMethods() throws NoSuchMethodException {
        Class<? extends Message> messageClass = Diverse.class;
        assertNotInternal(messageClass.getMethod("getText"));

        assertInternal(messageClass.getDeclaredMethod("getSerializedSize"));
        assertInternal(messageClass.getDeclaredMethod("newBuilderForType"));
        assertInternal(messageClass.getDeclaredMethod("parseFrom", byte[].class));
        assertInternal(messageClass.getDeclaredMethod("parseFrom", ByteBuffer.class));
        assertInternal(messageClass.getDeclaredMethod("parseDelimitedFrom", InputStream.class));
        assertInternal(messageClass.getDeclaredMethod("parseDelimitedFrom",
                                                      InputStream.class,
                                                      ExtensionRegistryLite.class));
        assertInternal(Region.class.getDeclaredMethod("internalGetValueMap"));
    }
}
