---
slug: core-jvm-dependency-dsl
branch: claude/server-client-dsl-c4b8c8
owner: claude
status: in-review
started: 2026-12-22
pr: https://github.com/SpineEventEngine/core-jvm-compiler/pull/158
related-memories:
  - igtest-stale-plugins
  - igtest-maven-local-priority
  - projectbuilder-in-memory-caches
---

## Goal

A project that applies `io.spine.core-jvm` adds the CoreJvm library with one call and
does not state the library version:

```kotlin
plugins {
    kotlin("jvm") version "<Kotlin version>"
    id("io.spine.core-jvm") version "<plugin version>"
}

spine.coreJvm.server()   // or `client()`
```

## Context

- Migrating the Hello example to v2 (https://github.com/spine-examples/hello/pull/81) made
  users state two versions: one for the plugin, and one for `spine-server` and
  `server-testlib`. The v1 Bootstrap plugin needed only one.
- `ModuleOptions` was meant to solve this, but it adds a dependency only if the build script
  accesses `spine.coreJvm.module`. It adds no test library, and its nested
  `module { kind = ... }` form does not compile in Kotlin DSL.
- No usages of `ModuleOptions` or `ModuleKind` were found outside their own code and spec.
  Checked: sibling checkouts in `/Users/sanders/Projects/Spine`, and a GitHub code search over
  `SpineEventEngine`.
- The branch is even with `origin/master` as of 2026-12-22. There are no open PRs.

## API

New members of `CoreJvmOptions`:

| Member | Effect |
|---|---|
| `server()` | `io.spine:spine-server` to `implementation`, `io.spine.tools:server-testlib` to `testImplementation` |
| `client()` | `io.spine:spine-client` to `implementation`, `io.spine.tools:client-testlib` to `testImplementation` |
| `libraryVersion: String` | The version of the CoreJvm library used by the two functions |

`libraryVersion` serves other artifacts of the library:

```kotlin
implementation("io.spine:spine-server-otel:${spine.coreJvm.libraryVersion}")
```

"CoreJvm Library" is already the term for these artifacts in `Meta.kt`. A plain `version`
could be read as the version of the plugin.

Removed: `CoreJvmOptions.module`, `ModuleOptions`, `ModuleKind`, `ArtifactRegistry`.

## Decisions

Items marked "probed" were checked on 2026-12-22 in scratch builds with Gradle 9.9.4 and
the published plugin `2.0.0-SNAPSHOT.132`. The probes added the same dependencies from a build
script, because the DSL does not exist yet.

1. **Dependencies are added immediately, without `afterEvaluate` or `withPlugin`.**
   The plugin already fails if applied before a JVM plugin: the Compiler plugin it applies
   requires `JavaPluginExtension` (probed). So whenever a script can call `server()`,
   `implementation` and `testImplementation` exist. Deferring would handle a case that
   cannot occur.
2. **Nothing is added without a call.** Protobuf-only modules and `base` of this repository
   apply the plugin and must not get the server.
3. **Repeated calls are harmless, and so is calling both functions.** Gradle keeps one copy of
   equal dependencies (probed). `spine-server` already exposes `spine-client`, and
   `server-testlib` exposes `client-testlib`. `server()` with `client()` therefore resolves to
   the same Spine artifacts as `server()` alone (probed). No check or error is needed.
4. **The DSL adds no repositories.** Those added by `ModuleOptions` are redundant in one mode
   of `dependencyResolutionManagement.repositoriesMode` and harmful in another:
   - `PREFER_PROJECT`, the Gradle default: `RootPlugin` of ToolBase, which the CoreJvm plugin
     applies, already adds Maven Local, Maven Central, and the Spine releases and snapshots
     (probed). Users declare nothing. Hello relies on this: it has repositories only
     under `pluginManagement`, which does not serve project dependencies.
   - `PREFER_SETTINGS` and `FAIL_ON_PROJECT_REPOS`: `RootPlugin` adds nothing, and users declare
     the repositories in `dependencyResolutionManagement` (probed). In the latter mode, accessing
     `module` fails the build today (probed).

   Removing `ModuleOptions` changes nothing in the default mode.
5. **There is no setter for the version.** The receptor check is built for a specific server,
   and an older one turns the check off. Standard Gradle means cover the exceptions:
   - A newer version: a constraint on `spine-server` and one on `server-testlib` (probed).
   - An older version: `resolutionStrategy.eachDependency` with `useVersion` for the CoreJvm
     modules (probed).
   - `strictly` with an older version does **not** work. It conflicts with the version
     the plugin declares, and resolution fails (probed).
6. **Both DSLs work without extra API.** Functions without parameters and a read-only property
   need no `Action` or `Closure` overloads. In Kotlin and Groovy, `spine.coreJvm.server()` and
   `spine { coreJvm { server() } }` are equivalent. The nested access was probed in Groovy with
   existing members of `coreJvm`; the new members are covered by the tests below.

## Plan

- [x] Bump the version to `2.0.0-SNAPSHOT.140`: a breaking change rounds up to the next ten.
      Do this first, so that `localPublish` does not overwrite the published `.132`.
- [x] `base/build.gradle.kts`: add `CoreJvm.serverTestLib` and `CoreJvm.clientTestLib` to
      `artifactMeta.addDependencies`. Update the comment that mentions `ModuleOptions`, and
      check whether `testImplementation(gradleKotlinDsl())` is still needed.
- [x] `Meta.kt`: add `serverTestLib` and `clientTestLib` to the `CoreJvm` object. They belong to
      `io.spine.tools`, while the object now assumes the `io.spine` group. Add the version,
      taken from the `server` artifact.
- [x] `CoreJvmOptions.kt`: add `server()`, `client()`, and `libraryVersion`. Keep the project
      passed to `injectProject()`, which the plugin calls while being applied. Remove `module`.
- [x] Delete the `module` package and `ModuleOptionsSpec`. `CoreJvmPluginIgTest` uses
      the repository URLs of `ArtifactRegistry`; move them to the test sources of `gradle-plugin`.
- [x] `CoreJvmOptionsSpec` in `base`, with the `java` plugin applied to the stub project:
  - `add the server and its test library`
  - `add the client and its test library`
  - `add no CoreJvm dependencies unless requested`
  - `add dependencies once, if called repeatedly`
  - `allow requesting both the server and the client`
  - `expose the version of the CoreJvm library`
  - `add no repositories`: compare the repositories before and after the calls, because
    the stub project applies `RootPlugin`, which may add its own
- [x] New `CoreJvmDependenciesIgTest` in `gradle-plugin`. Each test applies the published plugin
      by ID in a TestKit build and checks the *resolved* `compileClasspath` and
      `testCompileClasspath`. The expected version comes from the `core-jvm.version` system
      property, which the `test` task already sets.
  - `server()`, with repositories declared only in settings under `FAIL_ON_PROJECT_REPOS`
  - `client()`, which must not bring `spine-server`. The project declares no repositories and
    keeps the default mode, so this also covers the repositories added by `RootPlugin`
  - neither call: no `spine-server`, `spine-client`, or test libraries
  - a Groovy build script calling `server()` and reading `libraryVersion`

  Share the settings and build file fixtures with `CoreJvmPluginIgTest` instead of copying them.
  Its build file declares project repositories, so make that part optional.
- [x] `README.md`: a short "Adding CoreJvm dependencies" section with the two calls
      and `libraryVersion`. Say that repositories must be declared in settings only if
      `repositoriesMode` is not `PREFER_PROJECT`. Overriding the version gets one sentence and
      the `eachDependency` example. KDoc of the new members covers the added artifacts and
      configurations.
- [x] `docs/project.md`: mention the dependency DSL in the description of `base`.
- [x] Run `./gradlew build` and the `tests` build, then the `pre-pr` skill. Before trusting
      the integration tests, confirm that they run the plugin built from this branch
      (see `igtest-stale-plugins`).
- [x] Describe the breaking change in the PR, with the replacement:
      `module.kind.set(ModuleKind.SERVER)` becomes `server()`, and `CLIENT` becomes `client()`.

## Release order

Users get a new CoreJvm version through this DSL only after a plugin release. For M1:

1. Publish the CoreJvm libraries.
2. Set `CoreJvm.version` in this repository to that version.
3. Build and publish the plugin.

`core-jvm` itself applies an earlier plugin and must not call `server()` or `client()`.

## Out of scope

- Moving the Hello PR to the new DSL, which needs the plugin published first.
- Counterparts of v1 `webServer()`, `firebaseWebServer()`, and `withDatastore()`.
- The server which `routing` puts on the classpath of KSP processors. It stays as is.

## Log

- 2026-12-22 — drafted, awaiting approval.
- 2026-12-22 — corrected decision 4: `RootPlugin` adds the repositories in the default mode.
  Updated the README and test items accordingly. Still awaiting approval.
- 2026-12-22 — approved by the user, executing.
- 2026-12-22 — implemented; `./gradlew build dokkaGenerate`, including the `tests` build, passes.
- 2026-12-22 — `pre-pr` passed, PR opened, reviewer suggestions on the docs applied.
