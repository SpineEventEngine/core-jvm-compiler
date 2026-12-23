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

package io.spine.test.tools.core.jvm.stubs;

import com.google.protobuf.Message;

/**
 * The interface to be mixed into the code generated for {@code mixed_test.proto}.
 */
public interface WithUserId extends Message {

    /**
     * The accessor for {@code uid} proto fields on the generated code.
     */
    String getUid();
}
