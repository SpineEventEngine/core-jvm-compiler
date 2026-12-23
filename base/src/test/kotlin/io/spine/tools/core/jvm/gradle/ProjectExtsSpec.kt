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

package io.spine.tools.core.jvm.gradle

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.spine.tools.code.SourceSetName
import io.spine.tools.core.jvm.gradle.given.createCoreJvmOptions
import io.spine.tools.core.jvm.gradle.given.newProject
import io.spine.tools.fs.DirectoryName
import io.spine.tools.gradle.project.sourceSet
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Extensions for `Project` should")
internal class ProjectExtsSpec {

    @Test
    fun `obtain CoreJvm options`() {
        val project = newProject()
        val options = project.createCoreJvmOptions()
        project.coreJvmOptions shouldBe options
    }

    @Test
    fun `obtain the proto directory of a source set`() {
        val project = newProject()
        val expected = project.projectDir.toPath()
            .resolve("src")
            .resolve("main")
            .resolve("proto")
        project.protoDir(SourceSetName.main) shouldBe expected
    }

    @Test
    fun `return no proto files when a source set has no 'proto' extension`() {
        val project = newProject()
        project.pluginManager.apply("java")
        project.protoFiles(SourceSetName.main).shouldBeNull()
    }

    @Test
    fun `obtain proto files of a source set`() {
        val project = newProject()
        project.pluginManager.apply("java")
        val files = project.files("foo.proto")
        project.sourceSet(SourceSetName.main)
            .extensions
            .add("proto", files)
        project.protoFiles(SourceSetName.main) shouldBe files
    }

    @Test
    fun `name directories with generated code`() {
        generatedJavaDirName shouldBe DirectoryName.java
        generatedGrpcDirName shouldBe DirectoryName.grpc
    }
}
