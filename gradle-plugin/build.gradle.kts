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

import groovy.util.Node
import groovy.util.NodeList
import io.spine.dependency.build.Ksp
import io.spine.dependency.lib.AutoService
import io.spine.dependency.lib.Kotlin
import io.spine.dependency.lib.KotlinPoet
import io.spine.dependency.lib.Protobuf
import io.spine.dependency.local.Compiler
import io.spine.dependency.local.CoreJvm
import io.spine.dependency.local.CoreJvmCompiler
import io.spine.dependency.local.Spine
import io.spine.dependency.local.TestLib
import io.spine.dependency.local.Time
import io.spine.dependency.local.ToolBase
import io.spine.dependency.local.Validation
import io.spine.gradle.SpineTaskGroup
import io.spine.gradle.isSnapshot
import io.spine.gradle.publish.javadocJar
import io.spine.gradle.publish.sbom
import io.spine.gradle.publish.sourcesJar
import io.spine.gradle.report.license.LicenseReporter
import org.gradle.api.artifacts.component.ModuleComponentIdentifier

plugins {
    module
    id("io.spine.artifact-meta")
    `maven-publish`
    `plugin-publish`
    `write-manifest`
}
LicenseReporter.generateReportIn(project)

/**
 * The ID used for publishing this module.
 *
 * The ID is declared here, and not in the `CoreJvmCompiler` dependency object,
 * because that object belongs to the `config` submodule, which does not know
 * about this artifact yet. Consumer projects of the CoreJvm Compiler will be
 * able to refer to it via `CoreJvmCompiler` once `config` catches up.
 */
val moduleArtifactId: String = "core-jvm-gradle-plugin"

/**
 * The name under which the `gradlePlugin` block below declares the CoreJvm Gradle Plugin.
 *
 * `java-gradle-plugin` names the plugin marker publication, and its tasks, after it.
 */
val pluginDeclaration: String = "coreJvmCompilerPlugins"

/**
 * The name of the publication of the JAR of this module.
 *
 * `java-gradle-plugin` creates the publication from the `java` component, and
 * `plugin-publish` uploads its files to the Gradle Plugin Portal, finding it by this name.
 */
val pluginPublication: String = "pluginMaven"

/**
 * The modules whose classes and resources the JAR of this module packs into itself:
 * `grpc`, `ksp`, and `routing`.
 *
 * The configuration drives both `tasks.jar` below and the SBOM published with the JAR,
 * which describes these modules as bundled. It is not transitive: the JAR packs
 * the modules alone, and not their dependencies.
 */
val bundledModules: Configuration = configurations.create("bundledModules") {
    // The configuration is resolve-only; the legacy `create` defaults to consumable.
    isCanBeConsumed = false
    isTransitive = false
    requestRuntimeJars()
}

/**
 * The dependency on KotlinPoet, which the POM of this module declares.
 *
 * The routing KSP processor shipped in this JAR uses KotlinPoet when generating code.
 * The library comes to the KSP classpath as a genuine artifact rather than being bundled.
 * The Kotlin runtime is excluded because the Gradle and KSP runtimes provide it.
 */
val kotlinPoetKsp: ExternalModuleDependency =
    (dependencies.create(KotlinPoet.ksp) as ExternalModuleDependency).apply {
        exclude(group = "org.jetbrains.kotlin")
    }

/**
 * The dependencies of the JAR of this module, as its POM declares them:
 * the fat JAR of the `compiler-plugins` module, and KotlinPoet.
 *
 * The SBOM published with the JAR describes the dependency graph of
 * this configuration, rather than the runtime classpath of this module.
 */
val pluginJarPom: Configuration = configurations.create("pluginJarPom") {
    // The configuration is resolve-only; the legacy `create` defaults to consumable.
    isCanBeConsumed = false
    requestRuntimeJars()
}

artifactMeta {
    artifactId.set(moduleArtifactId)
    addDependencies(
        // Add Validation module dependencies that we use for project configuration
        // to which the CoreJvm Gradle Plugin is applied.
        Validation.javaBundle,
        Validation.runtime,

        // These dependencies are written for integration tests.
        Kotlin.GradlePlugin.lib,
        Protobuf.GradlePlugin.lib,
        Ksp.artifact(Ksp.gradlePlugin),
    )
    excludeConfigurations {
        // These describe the published JAR — what it packs, and what its POM
        // declares — and not what the plugin looks up at runtime.
        containing(*buildToolConfigurations, bundledModules.name, pluginJarPom.name)
    }
}

dependencies {
    compileOnly(gradleKotlinDsl())
    implementation(Compiler.pluginLib)
    implementation(Compiler.params)
    implementation(ToolBase.jvmTools)
    implementation(Validation.gradlePluginLib)
    implementation(Time.gradlePlugin)

    compileOnly(Protobuf.GradlePlugin.lib)
        ?.because("We access the Protobuf Gradle Plugin extension.")

    // Module dependencies.
    //
    // `:base` provides the `coreJvm` DSL and the settings protos of
    // the Compiler plugins. Its code reaches consumers inside the fat JAR
    // published by the `compiler-plugins` module; see `tuneDependencies()`
    // below.
    // `:grpc`, `:ksp`, and `:routing` provide no Compiler plugins and ship
    // inside the JAR of this module; see the `tasks.jar` configuration below.
    // The code-generation modules are referenced by name only;
    // see `CoreJvmCompilerPlugins`.
    listOf(
        ":base",
        ":grpc",
        ":routing"
    ).forEach {
        implementation(project(it)) {
            excludeJetBrainsAnnotations()
        }
    }

    // The modules whose classes the JAR of this module packs; see `bundledModules`.
    listOf(":grpc", ":ksp", ":routing").forEach {
        bundledModules(project(it))
    }

    // The dependencies declared by the POM of this module; see `pluginJarPom`.
    // The fat JAR goes in non-transitively: its own SBOM describes what it bundles
    // and depends on. Its shadowed variant carries the fat JAR, while the plain
    // `runtimeElements` of `:compiler-plugins` point at the JAR of its disabled `jar` task.
    pluginJarPom(project(":compiler-plugins")) {
        isTransitive = false
        attributes {
            attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.SHADOWED))
        }
    }
    pluginJarPom(kotlinPoetKsp)

    arrayOf(
        gradleApi(),
        gradleKotlinDsl(),
        gradleTestKit(),
        project(":base"), /* Open dependency objects to tests. */
        TestLib.lib,
        Kotlin.GradlePlugin.lib,
        ToolBase.pluginTestlib,
        testFixtures(project(":base")),
    ).forEach {
        testImplementation(it)
    }

    // The code-generation modules, for `CoreJvmCompilerPluginsSpec` verifying
    // the class names declared by `CoreJvmCompilerPlugins`.
    listOf(
        ":annotation",
        ":entity",
        ":signal",
        ":marker",
        ":message-group",
        ":uuid",
        ":comparable",
        ":app-query"
    ).forEach {
        testImplementation(project(it))
    }
}

/**
 * Packs the classes and resources of the Gradle-runtime modules into
 * the JAR of this module.
 *
 * The `grpc`, `ksp`, and `routing` modules provide no Compiler plugins.
 * Their code — the Gradle-facing plugins and the routing KSP processor —
 * runs inside the Gradle runtime, so it belongs to this JAR and not to
 * the fat JAR assembled by the `compiler-plugins` module. `RoutingPlugin`
 * points KSP at this artifact; see its `mavenCoordinates` property.
 *
 * The modules come from [bundledModules], whose resolved JARs carry
 * the dependencies on the tasks building them.
 */
tasks.jar {
    from(bundledModules.elements.map { jars -> jars.map { zipTree(it) } }) {
        exclude("META-INF/MANIFEST.MF")
        // Every module generates its own copy; this JAR carries its own.
        exclude("versions.properties")
    }
}

// `plugin-publish` adds the sources JAR and the Javadoc JAR to the `java` component,
// which `pluginPublication` is made of. It does so in `afterEvaluate`, reusing the tasks
// registered here. So, the Javadoc JAR takes the Javadoc generated by Dokka rather than
// the output of the `javadoc` task, which is disabled below. Both JARs cover this module
// alone, and not the modules that its JAR packs.
// Registered before any `afterEvaluate` action runs, `sourcesJar` also gets
// the dependencies that the `module` convention plugin and `io.spine.artifact-meta`
// wire there.
sourcesJar()
javadocJar()

// This module publishes no test fixtures.
with(components["java"] as AdhocComponentWithVariants) {
    listOf("testFixturesApiElements", "testFixturesRuntimeElements").forEach {
        withVariantsFromConfiguration(configurations[it]) { skip() }
    }
}

// Gradle Module Metadata would declare the dependencies of this module, while
// the JAR depends on those the POM declares; see `tuneDependencies()`.
val pluginMetadataTask = publicationTaskName("generateMetadataFile", pluginPublication)
tasks.withType<GenerateModuleMetadata>().configureEach {
    if (name == pluginMetadataTask) {
        enabled = false
    }
}

publishing {
    publications.withType<MavenPublication>().configureEach {
        if (name == pluginPublication) {
            // `groupId` and `version` are filled in by `CustomPublicationHandler`.
            artifactId = moduleArtifactId
            tuneDependencies()
            sbom {
                dependencies(pluginJarPom)
                bundled(bundledModules)
            }
        }
    }
}

/**
 * Replaces the dependencies of this module in the POM with those of its JAR:
 * the `runtime` dependency on the fat JAR artifact published by
 * the `compiler-plugins` module, and the one on KotlinPoet. Also removes
 * the platforms that the POM imports.
 *
 * The POM of the `java` component lists the runtime dependencies of this module,
 * including the modules that this JAR packs and those that the fat JAR bundles,
 * and imports the platforms that this module is built against, such as `kotlin-bom`.
 * The plugin classes in this thin JAR run on a consumer's build classpath
 * together with the code of the feature modules bundled into the fat JAR —
 * e.g., the settings DSL of `base`. The fat JAR POM, in turn, declares
 * the curated `runtime` dependencies of that code, so consumers receive them
 * transitively.
 *
 * The dependency on the fat JAR looks like this in `pom.xml`:
 * ```
 * <dependency>
 *     <groupId>io.spine.tools</groupId>
 *     <artifactId>core-jvm-plugins</artifactId>
 *     <version>${project.version}</version>
 *     <scope>runtime</scope>
 * </dependency>
 * ```
 */
private fun MavenPublication.tuneDependencies() {
    // Capture the values during the configuration phase: the `withXml` action
    // runs when the POM is generated, and must not reach out to `project`.
    val fatJarVersion = project.version.toString()
    val kotlinPoet = listOf(kotlinPoetKsp.group, kotlinPoetKsp.name, kotlinPoetKsp.version)
    val kotlinPoetExclusions = kotlinPoetKsp.excludeRules.map { it.group to (it.module ?: "*") }
    pom.withXml {
        val projectNode = asNode()
        (projectNode.get("dependencyManagement") as? NodeList)
            ?.filterIsInstance<Node>()
            ?.forEach { projectNode.remove(it) }
        val dependencies = emptyDependenciesNode()
        Node(dependencies, "dependency").let {
            Node(it, "groupId", Spine.toolsGroup)
            Node(it, "artifactId", CoreJvmCompiler.compilerPluginsArtifact)
            Node(it, "version", fatJarVersion)
            Node(it, "scope", "runtime")
        }

        // KotlinPoet, as declared by `kotlinPoetKsp`.
        Node(dependencies, "dependency").let {
            val (group, name, version) = kotlinPoet
            Node(it, "groupId", group)
            Node(it, "artifactId", name)
            Node(it, "version", version)
            Node(it, "scope", "runtime")
            Node(it, "exclusions").let { exclusions ->
                kotlinPoetExclusions.forEach { (excludedGroup, excludedModule) ->
                    Node(exclusions, "exclusion").let { exclusion ->
                        Node(exclusion, "groupId", excludedGroup)
                        Node(exclusion, "artifactId", excludedModule)
                    }
                }
            }
        }
    }
}

// As defined in `version.gradle.kts`.
// Do not publish to Gradle Plugin Portal snapshot versions.
// It is prohibited by their policy: https://plugins.gradle.org/docs/publish-plugin
val versionToPublish: String = extra["versionToPublish"] as String

val publishPlugins = tasks.named("publishPlugins") {
    enabled = !versionToPublish.isSnapshot()
}

tasks.publish {
    dependsOn(publishPlugins)
}

/**
 * Third-party artifacts resolved by the stub projects which the tests of
 * this module create via `ProjectBuilder`.
 *
 * Stub projects cannot reuse the dependency cache of the machine —
 * `ProjectBuilder` runs on in-memory caches — and are forbidden to go to
 * the network; see `StubResolution.kt` in the test fixtures of the `base`
 * module. The `prepareStubRepo` task below serves this configuration to
 * the stub projects as a local Maven repository. When a test fails with
 * "No cached version available for offline mode", add the missing artifact
 * here.
 */
val stubRepoDeps: Configuration = configurations.create("stubRepoDeps") {
    // The configuration is resolve-only; the legacy `create` defaults to consumable.
    isCanBeConsumed = false
}

dependencies {
    // Added to consumer projects by `CommonKspSettingsPlugin` of the `ksp` module.
    stubRepoDeps(AutoService.annotations)

    // Added to consumer projects by the Time Gradle Plugin.
    stubRepoDeps(Time.lib)
    stubRepoDeps(Time.javaExtensions)

    // Added to consumer projects by the routing infrastructure; see `Meta.kt` in `base`.
    stubRepoDeps(CoreJvm.server)
    stubRepoDeps(CoreJvm.client)

    // Added to consumer projects by the Validation Gradle Plugin.
    stubRepoDeps(Validation.runtime)
}

/**
 * Assembles a local Maven repository with [stubRepoDeps] for the stub
 * projects created by the tests of this module.
 *
 * The repository holds plain artifact files in the Maven directory layout,
 * without POMs; stub projects read it with the `artifact()` metadata sources.
 * See `applyStandard()` in `StandardRepos.kt` of the test sources.
 */
val prepareStubRepo = tasks.register("prepareStubRepo") {
    description = "Assembles a local Maven repository for the stub projects of the tests"
    group = SpineTaskGroup.name
    val artifacts = stubRepoDeps.incoming.artifacts.resolvedArtifacts
    inputs.files(stubRepoDeps).withPropertyName("stubRepoDeps")
    val repoDir = layout.buildDirectory.dir("stub-repo")
    outputs.dir(repoDir).withPropertyName("repoDir")
    doLast {
        val rootDir = repoDir.get().asFile
        artifacts.get().forEach { artifact ->
            val id = artifact.id.componentIdentifier as? ModuleComponentIdentifier
                ?: return@forEach
            val moduleDir = rootDir.resolve(id.group.replace('.', '/'))
                .resolve(id.module)
                .resolve(id.version)
            moduleDir.mkdirs()
            artifact.file.copyTo(moduleDir.resolve(artifact.file.name), overwrite = true)
        }
    }
}

/**
 * Tests use the artifacts published to `mavenLocal`, so we need to publish first.
 */
tasks.test {
    dependsOn(rootProject.tasks.named("localPublish"))
    dependsOn(prepareStubRepo)
    // The property name is defined by `STUB_REPOSITORY_PROPERTY` in `StubResolution.kt`.
    systemProperty("stub.repository", layout.buildDirectory.dir("stub-repo").get().asFile.path)
    // Lets TestKit fixtures pin `protobuf-java` on their buildscript classpath.
    systemProperty("protobuf.version", Protobuf.version)
    // Lets TestKit fixtures depend on the server for which the receptor check is built.
    systemProperty("core-jvm.version", CoreJvm.version)

    // `PluginMarkerPomSpec` and `PluginPomSpec` check the POMs of the plugin marker and of
    // the plugin artifact. Being inputs of the tests, the POMs make them rerun whenever
    // the patches in this file change them. The system properties are defined by
    // `PLUGIN_MARKER_POM_PROPERTY` and `PLUGIN_POM_PROPERTY` of these specs.
    mapOf(
        "${pluginDeclaration}PluginMarkerMaven" to "plugin.marker.pom",
        pluginPublication to "plugin.pom",
    ).forEach { (publication, property) ->
        val pom = layout.buildDirectory.file("publications/$publication/pom-default.xml")
        dependsOn(publicationTaskName("generatePomFile", publication))
        inputs.file(pom)
            .withPropertyName("${publication}Pom")
            .withPathSensitivity(PathSensitivity.NONE)
        systemProperty(property, pom.get().asFile.path)
    }
    // The property name is defined by `KOTLIN_POET_PROPERTY` in `PluginPomSpec`.
    systemProperty("kotlinpoet.ksp", KotlinPoet.ksp)
}

tasks {
    // There are no public Java types in this module.
    // The task fails complaining about this fact.
    javadoc {
        enabled = false
    }
}

gradlePlugin {
    website.set("https://spine.io/")
    vcsUrl.set("https://github.com/SpineEventEngine/core-jvm-compiler.git")
    plugins {
        val pluginTags = listOf(
            "ddd",
            "event-sourcing",
            "cqrs",
            "protobuf",
            "grpc",
            "codegen",
            "java",
            "kotlin",
            "jvm"
        )

        create(pluginDeclaration) {
            id = "io.spine.core-jvm"
            implementationClass = "io.spine.tools.core.jvm.gradle.plugins.CoreJvmPlugin"
            displayName = "Spine CoreJvm Compiler Plugins"
            description = "Compiles Protobuf files with custom options of CoreJvm Library"
            tags.set(pluginTags)
        }
    }
}

/**
 * Makes the POM of the `PluginMarkerMaven` publication refer to
 * the `core-jvm-gradle-plugin` artifact by a `runtime` dependency.
 *
 * `java-gradle-plugin` (applied via `plugin-publish`) creates the marker publication in
 * its own `afterEvaluate`, and injects into its POM a dependency whose coordinates are
 * copied from the publication named [pluginPublication] when the POM is generated.
 * That dependency has no scope.
 * So, the patch below replaces all the dependencies of the marker with a single `runtime`
 * dependency on `core-jvm-gradle-plugin`. `PluginMarkerPomSpec` checks the resulting POM.
 *
 * The `withXml` actions of a POM run in the order they are added. `java-gradle-plugin`
 * adds its own right after the marker publication is created, so the patch is added
 * in an `afterEvaluate` action that runs after the one of `java-gradle-plugin`.
 */
afterEvaluate {
    publishing {
        val pluginVersion = project.version.toString()
        publications.withType<MavenPublication>().configureEach {
            if (name.endsWith("PluginMarkerMaven")) {
                pom.withXml {
                    val dependencies = emptyDependenciesNode()
                    Node(dependencies, "dependency").let {
                        Node(it, "groupId", Spine.toolsGroup)
                        Node(it, "artifactId", moduleArtifactId)
                        Node(it, "version", pluginVersion)
                        Node(it, "scope", "runtime")
                    }
                }
            }
        }
    }
}

/**
 * Makes this configuration resolve the runtime JARs of the modules it holds,
 * as `runtimeClasspath` does.
 */
fun Configuration.requestRuntimeJars() {
    attributes {
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
        attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
        attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
        attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
    }
}

/**
 * Returns the name of the task of `maven-publish` that performs the given [action] for
 * the given [publication], such as `generatePomFileForPluginMavenPublication`.
 */
fun publicationTaskName(action: String, publication: String): String =
    "${action}For${publication.replaceFirstChar { it.uppercase() }}Publication"

/**
 * Finds or creates the `dependencies` node at the project node, and removes
 * all the dependencies it lists.
 */
private fun XmlProvider.emptyDependenciesNode(): Node {
    val nodeName = "dependencies"
    val projectNode = asNode()
    val dependencies = (projectNode.get(nodeName) as? NodeList)
        ?.firstOrNull() as? Node
        ?: projectNode.appendNode(nodeName)
    dependencies.children()
        .filterIsInstance<Node>()
        .forEach { dependencies.remove(it) }
    return dependencies
}
