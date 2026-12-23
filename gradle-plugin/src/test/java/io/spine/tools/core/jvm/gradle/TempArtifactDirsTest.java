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

package io.spine.tools.core.jvm.gradle;

import io.spine.testing.TempDir;
import io.spine.tools.core.jvm.gradle.given.StubProject;
import io.spine.tools.core.jvm.gradle.plugins.CoreJvmPlugin;
import io.spine.tools.java.fs.DefaultJavaPaths;
import org.gradle.api.Project;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

import static com.google.common.collect.Lists.newArrayList;
import static com.google.common.truth.Truth.assertThat;
import static io.spine.tools.core.jvm.gradle.Projects.getCoreJvmOptions;
import static io.spine.tools.core.jvm.StandardRepos.applyStandard;
import static java.util.stream.Collectors.toList;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("`DirsToClean` should")
class TempArtifactDirsTest {

    private Project project = null;
    private File projectDir = null;
    private CoreJvmOptions options = null;

    @BeforeEach
    void setUp() {
        projectDir = TempDir.forClass(TempArtifactDirsTest.class);
        project = StubProject.createAt(projectDir);
        var repositories = project.getRepositories();
        applyStandard(repositories);
        var plugins = project.getPluginManager();
        plugins.apply("java");
        plugins.apply("com.google.protobuf");
        plugins.apply(CoreJvmPlugin.ID);
        options = getCoreJvmOptions(project);
    }

    @Nested
    @DisplayName("return")
    class Return {

        @Test
        @DisplayName("default value, if not set")
        void defaultValue() {
            var actualDirs = actualDirs();

            assertThat(actualDirs).hasSize(1);
            assertNotEmptyAndIsInProjectDir(actualDirs.get(0));
        }

        private void assertNotEmptyAndIsInProjectDir(String path) {
            assertThat(path.trim())
                    .isNotEmpty();
            assertThat(path)
                    .startsWith(project.getProjectDir()
                                       .getAbsolutePath());
        }

        @Test
        @DisplayName("list, if array is set")
        void list() {
            options.tempArtifactDirs = newArrayList(newUuid(), newUuid());

            var actualDirs = actualDirs();
            assertThat(actualDirs)
                    .isEqualTo(options.tempArtifactDirs);
        }
    }

    @Test
    @DisplayName("include `.spine` dir, if exists")
    void includeSpineDir() throws IOException {
        var defaultProject = DefaultJavaPaths.at(projectDir);
        var spineDir = defaultProject.tempArtifacts();
        assertTrue(spineDir.mkdir());
        var generatedDir =
                defaultProject.generated()
                              .path()
                              .toFile()
                              .getCanonicalPath();

        var dirsToClean = actualDirs();

        assertThat(dirsToClean)
                .containsAtLeast(spineDir.getCanonicalPath(), generatedDir);
    }

    private List<String> actualDirs() {
        var result =
                TempArtifactDirs.getFor(project)
                                .stream()
                                .map(File::toString)
                                .collect(toList());
        return result;
    }

    static String newUuid() {
        var result = UUID.randomUUID()
                         .toString();
        return result;
    }
}
