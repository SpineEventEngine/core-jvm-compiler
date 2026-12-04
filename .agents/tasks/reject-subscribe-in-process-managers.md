---
slug: reject-subscribe-in-process-managers
branch: claude/subscribe-annotation-processmanager-74a08a
owner: claude
status: in-review
started: 2026-12-04
---

## Goal

Compilation of a project with the CoreJvm Gradle Plugin fails when a function
annotated with `@io.spine.core.Subscribe` is declared in a class derived from
`io.spine.server.procman.ProcessManager` or `io.spine.server.aggregate.Aggregate`,
in Java or Kotlin code. The error points at the function, names the class and
its kind, and suggests `@React`.

## Context

- The runtime ignores such functions: `ProcessManagerClass` in core-jvm builds
  its receptors only from the `@Assign`, `@React`, and `@Command` signatures, so
  a `@Subscribe` method of a process manager is dead code with no signal.
- `AggregateClass` likewise collects only `@Assign` and `@React` receptors
  (`@Apply` is handled separately), so aggregates are checked too.
- A runtime safety net is being added in core-jvm by a separate session
  (fail when the process manager model class is built).
- The only KSP processor shipped by this repo lives in the `routing` module.
  It is packed into the `core-jvm-gradle-plugin` JAR, which `RoutingPlugin`
  (always applied by `CoreJvmPlugin`) adds to every `ksp*` configuration.
  A separate module would bring its own `META-INF/services/...SymbolProcessorProvider`,
  which the `zipTree` merge of the plugin JAR does not combine; in one module,
  AutoService lists both providers in one file.
- core-jvm's `server` module applies `io.spine.core-jvm`, and two of its
  test fixtures (`NoCommandsProcessManager`, `ProjectProcessManager`) declare
  `@Subscribe` methods. They will fail compilation once core-jvm picks up
  the version with this check — the core-jvm session fixes them.

## Plan

- [x] Add `SubscribeProcessor` + `SubscribeProcessorProvider` (`@AutoService`)
  to the `routing` module, package `io.spine.tools.core.jvm.receptor`.
  - Skip the check when `ProcessManager` is not in the classpath
    (`@Subscribe` comes with `spine-core`, which does not need the server).
  - Defer symbols that do not `validate(apiFeatures = ...)`; the processor opts
    into all KSP `apiFeatures` (KSP 2.3 deprecates `validate()` without them).
- [x] Tests: `SubscribeProcessorSpec` — Java/Kotlin PMs, an indirect PM subclass,
  several subscribers reported, no error for a projection or `AbstractSubscriber`.
  - The shared KotlinCompileTesting setup moved to `newCompilation()` in `TestExts.kt`;
    Guava was added to its classpath (needed to resolve `AbstractSubscriber`).
- [x] KDoc of `RoutingPlugin.mavenCoordinates`, `routing` bullet in `docs/project.md`.
- [x] Version `2.0.0-SNAPSHOT.125` (`origin/master` moved to `.124` meanwhile).
- [x] `./gradlew build dokkaGenerate`, dependency reports.
- [x] Pre-PR reviewers: `kotlin-engineer`, `spine-code-review`, `review-docs`.
  - Deferral now waits on the supertypes of the declaring class (what the check
    reads) instead of `validate()` of the function, so a PM whose base class is
    generated in a later round is not silently skipped.
  - Added cases: generic PM, unresolved supertype, no server in the classpath.
- [x] Bring `RouteProcessor` to the same KSP API level: `apiFeatures` opt-in,
  a single `validate(apiFeatures = ...)` pass, `Route::class.java.name` instead
  of `qualifiedName!!`. Safe because the route checks read only value
  `parameters`, which KSP2 builds independently of the feature toggles.
  - Also dropped the uncommented `result!!` in `compileSilently()`.
- [x] Extend the check to aggregates (requested by the owner for this PR):
  `NonSubscribing` lists the base classes with the wording for each kind.
- [ ] Commit (bump, reports, change) — awaiting the owner.
- [ ] Merge `master` (now at `.124`, PR #145) and regenerate the dependency reports.

## Log

- 2026-12-04 — drafted, approved, executing
- 2026-12-04 — processor and tests done; `:routing:test` green (32 tests)
- 2026-12-04 — full `build dokkaGenerate` green; review fixes applied;
  `:routing:test` (35 tests), `:routing-tests:build`, `:routing:dokkaGenerate` green
- 2026-12-04 — `RouteProcessor` migrated; `:routing:test`, `:routing-tests:build` green;
  KSP no longer reports either of our processors as not opted in
