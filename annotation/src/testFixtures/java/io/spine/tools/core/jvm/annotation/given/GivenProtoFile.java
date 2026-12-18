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

package io.spine.tools.core.jvm.annotation.given;

import io.spine.code.proto.FileName;

/**
 * Test proto file names.
 *
 * <p>See {@code resources/annotator-plugin-test/src/main/proto/} directory for the files.
 */
public enum GivenProtoFile {

    NO_INTERNAL_OPTIONS("no_internal_options.proto"),
    NO_INTERNAL_OPTIONS_MULTIPLE("no_internal_options_multiple.proto"),
    OUTER_INTERNAL("outer_internal.proto"),
    INTERNAL_ALL_SERVICE("internal_all_service.proto"),
    INTERNAL_ALL_MULTIPLE("internal_all_multiple.proto"),
    INTERNAL_MESSAGE("internal_message.proto"),
    INTERNAL_MESSAGE_MULTIPLE("internal_message_multiple.proto"),
    INTERNAL_FIELD("internal_field.proto"),
    INTERNAL_FIELD_MULTIPLE("internal_field_multiple.proto"),
    SPI_SERVICE("spi_service.proto"),
    SPI_ALL("spi_all.proto"),
    DUPLICATION("combinations.proto"),
    REVERTING("reverting.proto");

    private final FileName fileName;

    GivenProtoFile(String value) {
        this.fileName = FileName.of(value);
    }

    public FileName fileName() {
        return fileName;
    }
}
