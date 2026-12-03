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

package io.spine.query;

import io.spine.query.given.EntityQueryTestEnv;
import io.spine.tools.query.ProjectView;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;

@DisplayName("`EntityQuery` should")
final class EntityQueryTest {

    @Test
    @DisplayName("allow to copy itself")
    void copyToEntityQuery() {
        var original = EntityQueryTestEnv.givenQuery();
        var destinationBuilder = ProjectView.query();
        original.copyTo(destinationBuilder);

        var copy = destinationBuilder.build();
        assertThat(copy).isEqualTo(original);
    }
    @Test
    @DisplayName("allow the conversion to a `RecordQuery`")
    void convertToRecordQuery() {
        var original = EntityQueryTestEnv.givenQuery();
        var copy = original.toRecordQuery();

        assertThat(copy.subject()).isEqualTo(original.subject());
        assertThat(copy.limit()).isEqualTo(original.limit());
        assertThat(copy.sorting()).isEqualTo(original.sorting());
    }
}
