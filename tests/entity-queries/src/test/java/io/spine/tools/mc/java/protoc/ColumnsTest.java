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

package io.spine.tools.mc.java.protoc;

import io.spine.tools.column.Project;
import io.spine.tools.column.ProjectCreation;
import io.spine.tools.column.ProjectView;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static io.spine.testing.Assertions.assertHasPrivateParameterlessCtor;
import static io.spine.tools.mc.java.protoc.given.ColumnsTestEnv.assertDoesNotContainMethod;
import static io.spine.tools.mc.java.protoc.given.ColumnsTestEnv.checkColumnName;

@SuppressWarnings("DuplicateStringLiteralInspection") // Random duplication.
@DisplayName("`ProtocPlugin`, when generating entity columns, should")
class ColumnsTest {

    @Nested
    @DisplayName("handle messages declared as `AGGREGATE` state and")
    class Aggregate {

        @Test
        @DisplayName("generate a nested `Column` class with a private c-tor")
        void havePrivateCtor() {
            assertHasPrivateParameterlessCtor(Project.Column.class);
        }

        @Test
        @DisplayName("generate a method which returns an `EntityColumn` for each message column")
        void generateColumnMethods() {
            checkColumnName(Project.Column.projectName(), "project_name");
            checkColumnName(Project.Column.status(), "status");
        }
    }

    @Nested
    @DisplayName("handle messages declared as `PROJECTION` state and")
    class Projection {

        @Test
        @DisplayName("generate a nested `Column` class with a private c-tor")
        void havePrivateCtor() {
            assertHasPrivateParameterlessCtor(ProjectView.Column.class);
        }

        @Test
        @DisplayName("generate a method which returns an `EntityColumn` for each message column")
        void generateColumnMethods() {
            checkColumnName(ProjectView.Column.projectName(), "project_name");
            checkColumnName(ProjectView.Column.status(), "status");
        }

        @Test
        @DisplayName("ignore nested columns")
        void ignoreNestedColumns() {
            assertDoesNotContainMethod(ProjectView.Column.class, "assignee");
            assertDoesNotContainMethod(ProjectView.Column.class, "name");
        }
    }

    @Nested
    @DisplayName("handle messages declared as `PROCESS_MANAGER` state and")
    class ProcessManager {

        @Test
        @DisplayName("generate a nested `Column` class with a private c-tor")
        void havePrivateCtor() {
            assertHasPrivateParameterlessCtor(ProjectCreation.Column.class);
        }

        @Test
        @DisplayName("generate a method which returns an `EntityColumn` for each message column")
        void generateColumnMethods() {
            checkColumnName(ProjectCreation.Column.projectName(), "project_name");
        }
    }
}
