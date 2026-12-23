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

/**
 * This is a handcrafted interface to be implemented in a message class.
 */
@SuppressWarnings("InterfaceNeverImplemented")
    // Implemented in generated code. When project is not built, analyzer fails to acknowledge that.
public interface UserRejection {

    @SuppressWarnings("override")
        // Cannot mark generated methods with `@Override` right now.
    String getId();
}
