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

package io.spine.query.given;

import io.spine.query.CustomColumn;

/**
 * Custom columns that define entity lifecycle.
 *
 * <p>Used in the smoke testing of entity query builders.
 */
public enum Lifecycle {

    ARCHIVED(new ArchivedColumn()),

    DELETED(new DeletedColumn());

    private final CustomColumn<?, Boolean> column;

    Lifecycle(CustomColumn<?, Boolean> column) {
        this.column = column;
    }

    /** Returns the column declaration. */
    public CustomColumn<?, Boolean> column() {
        return column;
    }
}
