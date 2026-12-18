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

package io.spine.tools.mc.java.rejection.gradle;

import io.spine.base.Identifier;
import io.spine.tools.rejections.CannotUpdateUsername;
import io.spine.validation.ValidationException;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("Rejection generation plugin should")
class RejectionPluginTest {

    @Test
    @DisplayName("generate a rejection, which extends `ThrowableMessage`")
    void generate() {
        var username = Identifier.newUuid();
        var rejection = CannotUpdateUsername.newBuilder()
                .setUsername(username)
                .build();
        var rejectionMessage = rejection.messageThrown();
        assertThat(rejectionMessage.getUsername())
                .isEqualTo(username);
    }

    @Test
    @Disabled("Until Validation migrates to the new Spine Compiler API")
    @DisplayName("generate the code throwing `ValidationException`" +
            " if a rejection message is not valid")
    @SuppressWarnings("ThrowableNotThrown") // Calling `build()` throws itself.
    void validate() {
        assertThrows(ValidationException.class, () -> CannotUpdateUsername.newBuilder().build());
    }
}
