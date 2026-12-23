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
import io.spine.dependency.build.Ksp
import io.spine.dependency.kotlinx.Coroutines
import io.spine.dependency.lib.Jackson
import io.spine.dependency.lib.JacksonV2
import io.spine.dependency.lib.JetBrainsAnnotations
import io.spine.dependency.lib.Kotlin
import io.spine.dependency.lib.Protobuf
import io.spine.dependency.local.Compiler
import io.spine.dependency.local.CoreJvmCompiler
import io.spine.dependency.local.Time
import io.spine.dependency.local.ToolBase
import io.spine.dependency.local.Validation
import io.spine.gradle.SpineTaskGroup
import io.spine.gradle.publish.sbom
import io.spine.gradle.publish.setup
import io.spine.gradle.report.license.LicenseReporter
import java.util.concurrent.ConcurrentHashMap
import java.util.jar.JarFile
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

plugins {
    module
    `maven-publish`
    id("com.gradleup.shadow")
    `write-manifest`
}
LicenseReporter.generateReportIn(project)

/**
 * The ID used for publishing this module.
 */
val moduleArtifactId: String = CoreJvmCompiler.compilerPluginsArtifact

dependencies {
    // The dependencies below shape the runtime classpath from which `shadowJar`
    // assembles the fat JAR. The library dependencies match those of
    // the `gradle-plugin` module — when changing them, mirror the change in
    // `gradle-plugin/build.gradle.kts`. The modules providing no Compiler
    // plugins — `:grpc`, `:ksp`, and `:routing` — ship inside the JAR of
    // `gradle-plugin` instead of this fat JAR. The classes of ToolBase and of
    // the Compiler, Validation, and Time Gradle plugins are excluded from
    // the fat JAR; see `pomDependencies` and `tasks.shadowJar` below.
    implementation(Compiler.pluginLib)
    implementation(Compiler.params)
    implementation(ToolBase.jvmTools)
    implementation(Validation.gradlePluginLib)
    implementation(Time.gradlePlugin)

    // Modules providing the Compiler plugins.
    listOf(
        ":base",
        ":annotation",
        ":entity",
        ":signal",
        ":marker",
        ":message-group",
        ":uuid",
        ":comparable",
        ":app-query"
    ).forEach {
        implementation(project(it)) {
            excludeJetBrainsAnnotations()
        }
    }
}

/**
 * The groups excluded from the dependencies which the POM of the fat JAR declares
 * on the Spine tools and on the Jackson libraries.
 */
val pomExcludedGroups: List<String> = listOf(
    "org.jetbrains.kotlin",
    "com.google.protobuf",
    "io.spine.tools",
)

/**
 * The `runtime` dependencies which the POM of the fat JAR declares, in their order in `pom.xml`.
 *
 * Declared once, as Gradle dependencies, they are the single source of what the fat JAR
 * depends on. `tuneDependencies()` writes `pom.xml` from them.
 */
val pomDependencies: List<ExternalModuleDependency> = listOf(
    /*
     * The Spine Compiler API, as there is no good way to remove all the dependencies
     * from the fat JAR artifact but leave just this one.
     *
     * It places the Spine Compiler API onto the build classpath, so that `core-jvm`
     * routines could apply it programmatically.
     */
    pomDependency(Compiler.api, excluding = pomExcludedGroups),

    /*
     * The Spine Compiler JVM module, due to the same reasons as stated above.
     *
     * It is required, in particular, to access the Proto definitions used by
     * CoreJvm Gradle plugin extension via `CoreJvmOptions`.
     */
    pomDependency(Compiler.jvm, excluding = pomExcludedGroups),

    // The Compiler Gradle plugin and its API, so that CoreJvm Gradle Plugin can add
    // them to a project.
    pomDependency(Compiler.pluginLib, excluding = pomExcludedGroups),
    pomDependency(Compiler.gradleApi, excluding = pomExcludedGroups),

    // The Compiler parameters, so that they are available in the classpath.
    pomDependency(Compiler.params, excluding = pomExcludedGroups),

    // The Validation bundle. We filter out the content of the `io/spine/tools/validation/`
    // directory from the fat JAR artifact, so we need to add the dependency on the bundle.
    pomDependency(Validation.javaBundle, excluding = pomExcludedGroups),

    // Similarly to the above, the Validation Gradle plugin artifact as well.
    pomDependency(Validation.gradlePluginLib, excluding = pomExcludedGroups),

    // The Time Gradle plugin, because we exclude its code from the fat JAR artifact.
    pomDependency(Time.gradlePlugin, excluding = pomExcludedGroups),

    /*
     * The ToolBase artifacts that the code bundled into the fat JAR depends on.
     *
     * Their classes are excluded from the fat JAR, so that Gradle resolves one version
     * of each artifact for the whole build classpath of a consumer project. A bundled
     * copy would shadow the version that the Spine Compiler Gradle plugin declares.
     * Relocating the bundled copies is not an option: the CoreJvm and Compiler Gradle
     * plugins share ToolBase types, e.g., `LibraryPlugin` and the `spine` extension.
     *
     * The `io.spine.tools` group is excluded from the dependencies of each artifact,
     * so the entries below name every ToolBase artifact that the bundled code needs.
     * Other ToolBase artifacts, such as PSI, are not listed: the code-generation
     * plugins meet them inside the Compiler CLI classpath, and the Gradle-facing code
     * does not use them.
     */
    pomDependency(ToolBase.pluginBase, excluding = pomExcludedGroups),
    pomDependency(ToolBase.gradlePluginApi, excluding = pomExcludedGroups),
    pomDependency(ToolBase.rootGradlePlugins, excluding = pomExcludedGroups),
    pomDependency(ToolBase.protobufSetupPlugins, excluding = pomExcludedGroups),
    pomDependency(ToolBase.jvmTools, excluding = pomExcludedGroups),
    pomDependency(ToolBase.code, excluding = pomExcludedGroups),
    pomDependency(ToolBase.fs, excluding = pomExcludedGroups),
    pomDependency(ToolBase.archive, excluding = pomExcludedGroups),
    pomDependency(ToolBase.javaCode, excluding = pomExcludedGroups),
    pomDependency(ToolBase.protoCode, excluding = pomExcludedGroups),

    // The Protobuf Gradle Plugin, so that we can add it from our code.
    pomDependency(Protobuf.GradlePlugin.lib),

    // The Protobuf Java library, so that we can add it from our code.
    pomDependency(Protobuf.javaLib),

    // The Protobuf Java Util library, used from the `compiler-params` module.
    // Since we exclude the dependencies on Protobuf, we need to add it manually.
    pomDependency(Protobuf.javaUtil),

    // The Protobuf Kotlin library, so that we can add it from our code.
    pomDependency(Protobuf.kotlin),

    // The KSP Gradle Plugin, through its plugin marker.
    pomDependency(Ksp.gradlePluginMarker()),

    /*
     * The Jackson libraries used at runtime by the code we bundle.
     *
     * Their classes are excluded from the fat JAR — see `pomProvidedModules`
     * near `tasks.shadowJar` — so that consumers receive genuine artifacts
     * that they can upgrade without waiting for a new release of
     * CoreJvm Compiler. SnakeYAML and SnakeYAML Engine are not listed here:
     * they come transitively, with the `jackson-dataformat-yaml` artifacts.
     */
    // Jackson 3.x, used by our own code.
    pomDependency(Jackson.core(), excluding = pomExcludedGroups),
    pomDependency(Jackson.databind(), excluding = pomExcludedGroups),
    pomDependency(Jackson.moduleKotlin(), excluding = pomExcludedGroups),
    pomDependency(Jackson.DataFormat.yaml(), excluding = pomExcludedGroups),
    pomDependency(Jackson.DataType.guava(), excluding = pomExcludedGroups),

    // The annotations artifact of the 2.x line, consumed by both lines.
    pomDependency(Jackson.annotations, excluding = pomExcludedGroups),

    // Jackson 2.x, pulled by the third-party code we bundle.
    pomDependency(JacksonV2.Core.core(), excluding = pomExcludedGroups),
    pomDependency(JacksonV2.Core.databind(), excluding = pomExcludedGroups),
    pomDependency(JacksonV2.DataFormat.yaml(), excluding = pomExcludedGroups),
    pomDependency(JacksonV2.DataType.guava(), excluding = pomExcludedGroups),
    pomDependency(JacksonV2.DataType.jdk8(), excluding = pomExcludedGroups),
    pomDependency(JacksonV2.Module.parameterNames(), excluding = pomExcludedGroups),
)

/**
 * The dependencies of the fat JAR, as its POM declares them.
 *
 * The SBOM published with the fat JAR describes the dependency graph of
 * this configuration, rather than the runtime classpath from which `shadowJar`
 * assembles the JAR.
 */
val fatJarPom: Configuration = configurations.create("fatJarPom") {
    // The configuration is resolve-only; the legacy `create` defaults to consumable.
    isCanBeConsumed = false
    requestRuntimeJars()
}
fatJarPom.dependencies.addAll(pomDependencies)

publishing {
    publications {
        create("fatJar", MavenPublication::class) {
            // `groupId` and `version` are filled in by `CustomPublicationHandler`.
            // The `artifactId` is set explicitly because the historical artifact
            // name predates the rename of this module to `compiler-plugins`.
            artifactId = moduleArtifactId
            artifact(tasks.shadowJar)
            // The SBOM published next to the JAR has no classifier either. With two such
            // artifacts, Gradle would declare the `pom` packaging instead of `jar`.
            pom.packaging = "jar"
            tuneDependencies(pomDependencies)
            sbom {
                dependencies(fatJarPom)
                bundled(tasks.shadowJar)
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
 * Creates the dependency on the module of the given [notation],
 * excluding the given groups from its own dependencies.
 *
 * JetBrains Annotations are always excluded, so that the POM does not bring to the build
 * classpath of a consumer project a version conflicting with the one pinned by Gradle.
 *
 * @see excludeJetBrainsAnnotations
 */
fun pomDependency(
    notation: String,
    excluding: List<String> = emptyList()
): ExternalModuleDependency =
    (dependencies.create(notation) as ExternalModuleDependency).apply {
        excluding.forEach { exclude(group = it) }
        excludeJetBrainsAnnotations()
    }

/**
 * Declares the given [dependencies] in the POM of this publication, with
 * the `runtime` scope and their exclusions.
 *
 * A dependency on `group:name:version` excluding the `org.jetbrains.kotlin` group
 * and JetBrains Annotations appears in `pom.xml` as:
 * ```
 * <dependency>
 *     <groupId>group</groupId>
 *     <artifactId>name</artifactId>
 *     <version>version</version>
 *     <scope>runtime</scope>
 *     <exclusions>
 *          <exclusion>
 *              <groupId>org.jetbrains.kotlin</groupId>
 *              <artifactId>*</artifactId>
 *          </exclusion>
 *          <exclusion>
 *              <groupId>org.jetbrains</groupId>
 *              <artifactId>annotations</artifactId>
 *          </exclusion>
 *     </exclusions>
 * </dependency>
 * ```
 */
private fun MavenPublication.tuneDependencies(dependencies: List<ExternalModuleDependency>) {
    // The `withXml` action runs when the POM is generated,
    // so it takes plain values rather than Gradle objects.
    // Gradle holds the exclude rules of a dependency in a set, so they are written
    // in the order in which `pomExcludedGroups` lists their groups, followed by
    // other groups in alphabetical order.
    val exclusionOrder = compareBy<ExcludeRule>(
        { it.group !in pomExcludedGroups },
        { pomExcludedGroups.indexOf(it.group) },
        { it.group },
        { it.module }
    )
    val entries = dependencies.map { dependency ->
        listOf(dependency.group, dependency.name, dependency.version) to
                dependency.excludeRules
                    .sortedWith(exclusionOrder)
                    .map { it.group to (it.module ?: "*") }
    }
    pom.withXml {
        val dependenciesNode = Node(asNode(), "dependencies")
        entries.forEach { (coordinates, exclusions) ->
            val (group, name, version) = coordinates
            Node(dependenciesNode, "dependency").let { dependency ->
                Node(dependency, "groupId", group)
                Node(dependency, "artifactId", name)
                Node(dependency, "version", version)
                Node(dependency, "scope", "runtime")
                if (exclusions.isNotEmpty()) {
                    val exclusionsNode = Node(dependency, "exclusions")
                    exclusions.forEach { (excludedGroup, excludedModule) ->
                        Node(exclusionsNode, "exclusion").let {
                            Node(it, "groupId", excludedGroup)
                            Node(it, "artifactId", excludedModule)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Disable the `jar` task to free up the name of the resulting archive.
 *
 * `tasks.shadowJar` below sets the empty `archiveClassifier`, claiming the file
 * name which the `jar` task would produce. Before the split of the `plugins`
 * module, the `plugin-publish` plugin — applied for the Gradle-plugin side —
 * resolved the clash by moving the plain JAR to the `main` classifier.
 * This module no longer applies `plugin-publish`, and the plain JAR of
 * a module without sources is of no use, so it is turned off entirely.
 * Otherwise, Gradle fails the build: the publication and verification tasks
 * consume the archive path without depending on the `jar` task.
 */
tasks.jar {
    enabled = false
}

tasks.publish {
    dependsOn(tasks.shadowJar)
}

/**
 * Obtains the `group:name` part of a Maven coordinate,
 * which may or may not carry the version part.
 */
fun moduleOf(coordinate: String): String =
    coordinate.split(':').let { "${it[0]}:${it[1]}" }

/**
 * The `group:name` coordinates of the IntelliJ Platform artifacts coming from ToolBase.
 */
val intellijPlatformArtifacts: Set<String> = setOf(
    ToolBase.intellijPlatform,
    ToolBase.intellijPlatformJava,
).mapTo(mutableSetOf(), ::moduleOf)

/**
 * Modules whose content must never be bundled, even though they are present
 * on the runtime classpath outside the IntelliJ Platform dependency graph.
 *
 * Their classes are already excluded by the path patterns in `tasks.shadowJar`.
 * Excluding the whole modules also keeps their resource entries — Kotlin module
 * metadata, `ServiceLoader` registrations, embedded IntelliJ Platform
 * descriptors — out of the fat JAR.
 *
 * The Kotlin runtime libraries come with the Gradle runtime. The KSP artifacts
 * come with the KSP Gradle plugin declared in `pom.xml`. The JetBrains
 * annotations are compile-time only.
 */
val runtimeProvidedModules: Set<String> = buildSet {
    addAll(Kotlin.StdLib.modules)
    add(Kotlin.reflect)
    addAll(Coroutines.modules)
    add("${JetBrainsAnnotations.groupId}:${JetBrainsAnnotations.artifactId}")
    add(Ksp.symbolProcessingAaEmb)
}

/**
 * Modules excluded from the fat JAR in favor of the `runtime` dependencies
 * declared in `pom.xml`; see `pomDependencies` above.
 *
 * Every module that `pom.xml` declares is excluded by the dependency filter
 * of `tasks.shadowJar`, and not only by the paths of its entries. The SBOM
 * published with the fat JAR learns what the JAR bundles from that filter,
 * so a module which the filter leaves in would be described as bundled.
 *
 * The set is intentionally wider than the list in `pom.xml`. Whole module
 * families are excluded here, while `pom.xml` declares only the artifacts
 * whose classes used to be bundled. For a family member absent from
 * the runtime classpath — e.g. `jackson-dataformat-xml` — the exclusion
 * is a no-op. The same holds for a member that only the IntelliJ Platform
 * artifacts bring — `jackson-jr-objects` and the 2.x `jackson-module-kotlin`
 * — which the dependency filter excludes anyway. `JacksonV2` declares both,
 * so the version forcing can name them instead of repeating their
 * coordinates as string literals.
 *
 * Consumers receive these libraries as ordinary Maven artifacts, so they can
 * upgrade them via the standard dependency resolution without waiting for
 * a new version of CoreJvm Compiler.
 */
val pomProvidedModules: Set<String> = buildSet {
    // Every module declared in `pom.xml`.
    pomDependencies.forEach { add("${it.group}:${it.name}") }

    // Whole Jackson 2.x families.
    addAll(JacksonV2.Core.modules)
    addAll(JacksonV2.DataFormat.modules)
    addAll(JacksonV2.DataType.modules)
    addAll(JacksonV2.Module.modules)

    /*
     * Not declared in `pom.xml` explicitly: these come to consumers
     * transitively, with the `jackson-dataformat-yaml` artifacts declared
     * there. There are no dependency objects for them because no Spine
     * module declares them directly.
     */
    add("org.yaml:snakeyaml")
    add("org.snakeyaml:snakeyaml-engine")

    /*
     * These come to consumers transitively, with `protobuf-gradle-plugin`
     * declared in `pom.xml`. There are no dependency objects for them
     * because no Spine module declares them directly.
     */
    add("com.google.gradle:osdetector-gradle-plugin")
    add("kr.motd.maven:os-maven-plugin")
}

/**
 * The fat JAR of the Spine Compiler CLI — the platform in whose classpath
 * the CoreJvm Compiler plugins run.
 *
 * The [providedByCli] predicate below inspects this JAR to find out which
 * modules of the runtime classpath the platform already contains.
 */
val compilerCli: Configuration = configurations.create("compilerCli") {
    isTransitive = false
    // The configuration is resolve-only; the legacy `create` defaults to consumable.
    isCanBeConsumed = false
}

dependencies {
    compilerCli(Compiler.fatCli)
}

/**
 * Obtains the names of the class file entries stored in the given JAR.
 *
 * Entries of multi-release copies are normalized to their top-level form.
 */
fun classFileNamesOf(jar: File): List<String> {
    val multiRelease = Regex("^META-INF/versions/\\d+/")
    JarFile(jar).use { jarFile ->
        return jarFile.entries().asSequence()
            .map { it.name }
            .filter { it.endsWith(".class") }
            .map { it.replaceFirst(multiRelease, "") }
            .toList()
    }
}

/**
 * Obtains the packages of the class files stored in the given JAR.
 */
fun packagesOf(jar: File): Set<String> =
    classFileNamesOf(jar)
        .asSequence()
        .filterNot { it.startsWith("META-INF/") }
        .map { it.substringBeforeLast('/', "") }
        .filter { it.isNotEmpty() }
        .toSet()

/**
 * The packages of the class files bundled into the Compiler CLI fat JAR.
 *
 * The JAR is resolved the first time [providedByCli] needs it — during
 * the execution of `tasks.shadowJar` — to avoid resolution during
 * the configuration phase.
 */
val cliPackages: Set<String> by lazy {
    packagesOf(compilerCli.singleFile)
}

/**
 * The cache of the per-module verdicts of [providedByCli].
 *
 * The map is concurrent because the Shadow plugin does not document
 * the threading of its dependency-filter predicate.
 */
val cliCoverage = ConcurrentHashMap<String, Boolean>()

/**
 * Tells whether the Compiler CLI fat JAR fully contains the given dependency,
 * making its bundling into the fat JAR of this module unnecessary.
 *
 * A dependency qualifies when every package of its class files is present in
 * the CLI JAR. Comparing packages rather than individual class files tolerates
 * version differences between the runtime classpath of this module and
 * the content of the CLI.
 *
 * The CLI is absent from a consumer's build classpath, so the modules that
 * the Gradle-facing code uses reach it another way. The ToolBase artifacts
 * are declared in `pom.xml`; see `pomDependencies`. The `io.spine` libraries —
 * Base, Logging, the Validation runtime — come transitively, as genuine Maven
 * artifacts declared by the POMs of the ToolBase and Spine Compiler modules:
 * unlike `io.spine.tools`, their group is not excluded in `pom.xml`.
 *
 * The predicate is self-correcting in both directions. When a new CLI version
 * starts bundling a module, the module is dropped from the fat JAR of this
 * artifact — safely, because the code-generation plugins meet it inside
 * the CLI classpath. When the CLI stops bundling a module, the module gets
 * into the fat JAR again, where the `verifyBundledPackages` task flags it,
 * unless its packages already belong to the `expectedPackages` allowlist.
 * This addresses the silent inversion once caused by the entry-based
 * exclusion of the IntelliJ Platform content; see the comment at
 * `tasks.shadowJar` below.
 */
fun providedByCli(dependency: ResolvedDependency): Boolean {
    val module = "${dependency.moduleGroup}:${dependency.moduleName}"
    return cliCoverage.computeIfAbsent(module) { _: String ->
        val packages = dependency.moduleArtifacts.asSequence()
            .map { it.file }
            .filter { it.name.endsWith(".jar") }
            .flatMap { packagesOf(it) }
            .toSet()
        packages.isNotEmpty() && cliPackages.containsAll(packages)
    }
}

/**
 * Obtains the `group:name` coordinates of a module component,
 * or `null` if this component is a project.
 */
fun ResolvedComponentResult.moduleKey(): String? =
    (id as? ModuleComponentIdentifier)?.run { "$group:$module" }

/**
 * Calculates the modules that are present on the runtime classpath only because
 * the IntelliJ Platform artifacts depend on them.
 *
 * The function traverses the resolved runtime classpath graph without following
 * the dependency edges of the IntelliJ Platform artifacts, and returns the modules
 * of the full graph that were not visited, plus the artifacts themselves.
 *
 * A module that our own code needs as well — e.g. Guava, which is also among
 * the IntelliJ Platform dependencies — stays reachable via other graph edges,
 * and so does not get into the result.
 */
fun intellijPlatformOnlyModules(): Set<String> {
    val resolution = configurations.runtimeClasspath.get().incoming.resolutionResult
    val visited = mutableSetOf<ComponentIdentifier>()
    val reachable = mutableSetOf<String>()
    val queue = ArrayDeque(listOf(resolution.root))
    while (queue.isNotEmpty()) {
        val component = queue.removeFirst()
        if (!visited.add(component.id)) {
            continue
        }
        val module = component.moduleKey()
        if (module in intellijPlatformArtifacts) {
            continue
        }
        module?.let(reachable::add)
        component.dependencies.asSequence()
            .filterIsInstance<ResolvedDependencyResult>()
            .filterNot { it.isConstraint }
            .forEach { queue.add(it.selected) }
    }
    val allModules = resolution.allComponents.mapNotNull { it.moduleKey() }
    return allModules.toSet() - reachable
}

tasks.shadowJar {
    /*
     * Exclude the IntelliJ Platform artifacts and their dependencies from the fat JAR.
     * They are present on the runtime classpath transitively, via `psi-java` of ToolBase,
     * and are of no use for the Gradle plugins shipped in this JAR.
     *
     * The exclusion is keyed off the declared module coordinates rather than off
     * the entry names found inside the IntelliJ Platform JARs. A content-derived
     * exclusion silently inverts when upstream changes what it bundles: once
     * the IntelliJ Platform artifacts stopped fat-jarring their third-party code
     * and declared it as ordinary POM dependencies, the entry-based rule excluded
     * nothing, and the whole dependency set leaked into this JAR unrelocated,
     * shadowing genuine artifacts on consumers' build classpaths.
     *
     * The `verifyBundledPackages` task below guards this invariant.
     *
     * The classpath graph is queried lazily, when the task runs, to avoid
     * resolution during the configuration phase.
     */
    val intellijPlatformModules by lazy { intellijPlatformOnlyModules() }

    // Track the CLI JAR as an input, so that a change in its content re-runs
    // this task with re-evaluated `providedByCli` verdicts.
    inputs.files(compilerCli)
        .withPropertyName("compilerCliJar")
        .withPathSensitivity(PathSensitivity.NONE)

    dependencies {
        exclude { dependency ->
            val module = "${dependency.moduleGroup}:${dependency.moduleName}"
            module in runtimeProvidedModules
                    || module in pomProvidedModules
                    || module in intellijPlatformModules
                    || providedByCli(dependency)
        }
    }

    exclude(
        /*
         * Exclude Kotlin runtime because it will be provided by the Gradle runtime.
         */
        "kotlin/**",
        "META-INF/versions/*/kotlin/**", // Multi-release copies of the above.

        /*
         * Exclude these kotlinx packages provided by Compiler CLI.
         *
         * The rest of `kotlinx` should stay.
         */
        "kotlinx/coroutines/**",
        "kotlinx/atomicfu/**",
        "kotlinx/datetime/**",

        // Debug metadata of the Coroutines library, which lives outside `kotlinx/`.
        "_COROUTINE/**",

        /*
         * Protobuf runtime and Gradle plugin will be available in the classpath because
         * fat JAR has the Maven `runtime` dependency on it.
         * Please see manipulations with `pom.xml` in the `publishing` block above.
         */
        "com/google/protobuf/**",
        "META-INF/gradle-plugins/com.google.protobuf.properties",

        /*
         * Gson comes to consumers with `protobuf-java-util` via the `runtime`
         * dependency in `pom.xml`, similarly to the Protobuf entries above.
         */
        "com/google/gson/**",

        /*
         * Strip annotation-only libraries pulled in transitively, e.g. by Guava.
         * The plugins do not need them at runtime.
         */
        "com/google/errorprone/**",
        "com/google/j2objc/**",
        "org/intellij/**",
        "org/jetbrains/annotations/**",
        "org/jspecify/**",

        /*
         * Excluding these types to avoid clashes at user's build classpath.
         *
         * The Compiler Gradle plugin will be added to the user's build via a dependency.
         * See the `pom.xml` manipulations above.
         */
        "io/spine/tools/compiler/**",
        "spine/compiler/**", // Protobuf definitions
        "META-INF/gradle-plugins/io.spine.compiler.properties", // Plugin declaration

        // Strip `ArtifactMeta` for:
        "META-INF/io.spine/io.spine.tools_compiler-gradle-plugin.meta", // Compiler Gradle Plugin

        // Strip code provided by the Spine Compiler CLI fat JAR.
        "android/**",
        "com/google/api/**",
        "com/google/apps/**",
        "com/google/cloud/**",
        "com/google/geo/**",
        "com/google/logging/**",
        "com/google/longrunning/**",
        "com/google/rpc/**",
        "com/google/shopping/**",
        "com/google/type/**",
        "com/palantir/**",
        "com/github/benmanes/caffeine/**",
        "io/grpc/**",
        "io/perfmark/**",
        "fj/**",
        "javax/annotation/**",

        // Strip the Validation library code generation code.
        // It is going to be available as runtime dependencies via `pom.xml`.
        "io/spine/tools/validation/**",

        // Strip the code of Time Gradle plugin.
        // It is going to be available via `pom.xml`.
        "io/spine/tools/time/**",

        /*
         * Exclude Gradle types that are present on the runtime classpath anyway,
         * via the Gradle runtime.
         */
        "org/gradle/**",

        // These types should be available at runtime via the Kotlin compiler.
        "ksp/**",
        "META-INF/versions/*/ksp/**", // Multi-release copies of the above.
        "com/google/devtools/ksp/**",

        // Do not declare third-party Gradle plugins,
        // especially those stripped above.
        "META-INF/gradle-plugins/com.google**",

        // Exclude license files that cause or may cause issues with LicenseReport.
        // We analyze these files when building artifacts we depend on.
        "about_files/**",
        "license/**",
        "META-INF/LICENSE*",
        "META-INF/NOTICE*",
        "META-INF/AL2.0",
        "META-INF/LGPL2.1",

        // Maven metadata and Android tooling rules of the merged libraries.
        "META-INF/maven/**",
        "META-INF/proguard/**",
        "META-INF/com.android.tools/**",

        "ant_tasks/**", // `resource-ant.jar` is of no use here.

        /* Exclude `https://github.com/JetBrains/pty4j`.
          We don't need the terminal. */
        "resources/com/pty4j/**",

        /*
         * IntelliJ Platform registry defaults embedded in `psi-java` of ToolBase.
         * The genuine IntelliJ Platform artifacts provide this file
         * on the Spine Compiler classpath.
         */
        "misc/registry.properties",

        // Protobuf files.
        "google/**",
        "spine/**",
        "src/**",

        // Java source code files of the package `org.osgi`.
        "OSGI-OPT/**",

        // OSGi manifest fragments, including copies in multi-release JARs.
        "OSGI-INF/**",
        "META-INF/versions/*/OSGI-INF/**",
    )

    /* The archive has way too many items. So use the Zip64 mode. */
    isZip64 = true

    /* Prevent Gradle setting something like `osx-x86_64`. */
    archiveClassifier.set("")

    setup()
}

/**
 * The package prefixes of the class files expected in the fat JAR.
 *
 * The list feeds the `verifyBundledPackages` task below. When a new runtime
 * dependency must be bundled, extend the list consciously: every bundled class
 * is served unrelocated, so it shadows a class with the same name coming from
 * a genuine artifact on a consumer's build classpath.
 */
val expectedPackages = listOf(
    /*
     * The code of this repository.
     *
     * ToolBase must not appear here: consumers receive its artifacts via `pom.xml`;
     * see `pomDependencies`. Nor must the Spine libraries or Guava. Consumers
     * receive them transitively, and the code-generation plugins meet them inside
     * the Compiler CLI classpath; see `providedByCli`.
     */
    "io/spine/tools/core/",

    // KotlinPoet, for Kotlin code generation.
    "com/squareup/kotlinpoet/",
)

/**
 * Verifies that the fat JAR contains only class files of [expectedPackages].
 *
 * The task guards against silent re-appearance of third-party code in the fat JAR,
 * like the one that happened when the IntelliJ Platform artifacts stopped bundling
 * their dependencies and declared them as ordinary POM dependencies instead.
 * See the dependency filter in `tasks.shadowJar` above for details.
 */
val verifyBundledPackages = tasks.register("verifyBundledPackages") {
    description = "Verifies that the fat JAR bundles only classes of expected packages"
    group = SpineTaskGroup.name
    val archive = tasks.shadowJar.flatMap { it.archiveFile }
    inputs.file(archive).withPathSensitivity(PathSensitivity.NONE)
    val marker = layout.buildDirectory.file("verifyBundledPackages/verified.txt")
    outputs.file(marker)
    doLast {
        val offenders = classFileNamesOf(archive.get().asFile)
            .filterNot { name -> expectedPackages.any { name.startsWith(it) } }
            .sorted()
        if (offenders.isNotEmpty()) {
            val preview = offenders.take(30).joinToString(System.lineSeparator())
            throw GradleException(
                "The fat JAR contains ${offenders.size} class file(s)" +
                        " outside the expected packages, e.g.:" +
                        System.lineSeparator() + preview
            )
        }
        marker.get().asFile.run {
            parentFile.mkdirs()
            writeText("ok")
        }
    }
}

tasks.shadowJar {
    finalizedBy(verifyBundledPackages)
}

tasks.check {
    dependsOn(verifyBundledPackages)
}

/**
 * Obtains the descendants of this element with the given tag name.
 */
fun Element.descendants(tag: String): List<Element> =
    getElementsByTagName(tag).let { nodes ->
        (0 until nodes.length).map { nodes.item(it) as Element }
    }

/**
 * Obtains the `groupId:artifactId` coordinates of this `dependency` or `exclusion` element.
 *
 * The coordinates of a `dependency` precede its exclusions, so the first
 * descendants with these names belong to the element itself.
 */
fun Element.coordinates(): String =
    listOf("groupId", "artifactId").joinToString(":") { descendants(it).first().textContent }

/**
 * Verifies that every dependency in the POM of the fat JAR excludes JetBrains Annotations.
 *
 * A single dependency without the exclusion can bring the module back to the build classpath
 * of a consumer project, where it may conflict with the version pinned by Gradle.
 * Whether Gradle resolves the conflict depends on the rest of the dependency graph,
 * so a successful build of a consumer project does not prove that the POM is correct.
 *
 * @see excludeJetBrainsAnnotations
 */
val verifyPomExclusions = tasks.register("verifyPomExclusions") {
    description = "Verifies that the POM of the fat JAR excludes JetBrains Annotations"
    group = SpineTaskGroup.name
    val pomFile = tasks.named<GenerateMavenPom>("generatePomFileForFatJarPublication")
        .map { it.destination }
    inputs.file(pomFile).withPathSensitivity(PathSensitivity.NONE)
    val marker = layout.buildDirectory.file("verifyPomExclusions/verified.txt")
    outputs.file(marker)
    doLast {
        val annotations = "${JetBrainsAnnotations.groupId}:${JetBrainsAnnotations.artifactId}"
        val declared = DocumentBuilderFactory.newInstance()
            .newDocumentBuilder()
            .parse(pomFile.get())
            .documentElement
            .descendants("dependency")
        if (declared.isEmpty()) {
            throw GradleException(
                "The POM of the fat JAR declares no dependencies: `${pomFile.get()}`."
            )
        }
        val offenders = declared
            .filter { dependency ->
                dependency.descendants("exclusion").none { it.coordinates() == annotations }
            }
            .map { it.coordinates() }
        if (offenders.isNotEmpty()) {
            throw GradleException(
                "Dependencies in the POM of the fat JAR that do not exclude" +
                        " `$annotations` (${offenders.size}):" +
                        System.lineSeparator() + offenders.joinToString(System.lineSeparator())
            )
        }
        marker.get().asFile.run {
            parentFile.mkdirs()
            writeText("ok")
        }
    }
}

// Publishing does not run `check`, so it depends on the verification directly.
tasks.withType<AbstractPublishToMaven>().configureEach {
    dependsOn(verifyPomExclusions)
}

tasks.check {
    dependsOn(verifyPomExclusions)
}
