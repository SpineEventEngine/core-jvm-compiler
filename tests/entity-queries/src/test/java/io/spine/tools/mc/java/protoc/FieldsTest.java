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

import io.spine.base.EventMessageField;
import io.spine.base.SubscribableField;
import io.spine.query.EntityStateField;
import io.spine.tools.column.Project;
import io.spine.tools.column.ProjectCreated;
import io.spine.tools.column.ProjectName;
import io.spine.tools.column.ProjectView;
import io.spine.tools.mc.java.protoc.given.ProjectNameField;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.testing.Assertions.assertHasPrivateParameterlessCtor;

@DisplayName("`ProtocPlugin`, when generating subscribable fields, should")
class FieldsTest {

    @Test
    @DisplayName("generate a nested `Field` class with a private c-tor")
    void havePrivateCtor() {
        assertHasPrivateParameterlessCtor(Project.Field.class);
    }

    @Test
    @DisplayName("generate a method which returns a `SubscribableField` for each message field")
    void generateFieldMethods() {
        checkFieldPath(Project.Field.id(), "id");
        checkFieldPath(Project.Field.projectName(), "project_name");
        checkFieldPath(Project.Field.status(), "status");
        checkFieldPath(Project.Field.parentProject(), "parent_project");
        checkFieldPath(Project.Field.assignee(), "assignee");
    }

    @Test
    @DisplayName("expose nested fields through recursively generated nested classes")
    void generateNestedFields() {
        checkFieldPath(Project.Field.projectName().value(), "project_name.value");
    }

    @Test
    @DisplayName("generate nested classes only once in case of cyclic field references")
    void handleCyclicReferences() {
        var parentProjectField = Project.Field.parentProject();

        checkFieldPath(parentProjectField.parentProject(), "parent_project.parent_project");
        assertThat(parentProjectField.getClass())
             .isEqualTo(parentProjectField.parentProject().getClass());
    }

    @Test
    @DisplayName("mark event message fields as `EventMessageField`")
    void markEventMessageFields() {
        var field = ProjectCreated.Field.id();
        assertThat(field.getClass()).isAssignableTo(EventMessageField.class);
    }

    @Test
    @DisplayName("mark entity state fields as `EntityStateField`")
    void markEntityStateFields() {
        var field = ProjectView.Field.id();
        assertThat(field.getClass()).isAssignableTo(EntityStateField.class);
    }

    @Test
    @DisplayName("generate fields for a custom type according to the Model Compiler configuration")
    void markCustomTypes() {
        var field = ProjectName.Field.value();
        assertThat(field.getClass()).isAssignableTo(ProjectNameField.class);
    }

    private static void checkFieldPath(SubscribableField field, String expectedFieldPath) {
        assertThat(field.getField().toString()).isEqualTo(expectedFieldPath);
    }
}
