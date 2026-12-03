---
slug: app-query-plugin
branch: claude/app-query-plugin-e5122f
owner: claude
status: in-progress
started: 2026-12-03
related-memories:
  - one-pipeline-run-per-spec-class
  - prototap-build-cache
  - config-owned-buildsrc-reverts
---

## Goal

CoreJvm Compiler generates code for Application Queries. In a file matching
the App Query file patterns (by default, a name ending with `queries.proto`,
`io.spine.base.MessageFile.QUERIES`), a top-level message which nests both
`Query` and `Response` declares an App Query: the Java class of its `Query`
implements `io.spine.base.AppQueryMessage<…Response>`, with the canonical
Java name of the `Response` as the type argument. A top-level message nesting
neither stays as it is. A top-level message nesting exactly one of the two
fails the compilation with an error naming the file and the line. A query file
must set `java_multiple_files = true`; otherwise the compilation fails.

## Context

- PR 2 of 4 bringing App Queries and read-side filters of Spine TS to the JVM.
  PR 1 is `SpineEventEngine/base-libraries#978` (approved, not merged): it adds
  `AppQueryMessage<R : Message> : KnownMessage` and `MessageFile.QUERIES` in
  Base `2.0.0-SNAPSHOT.472`. PR 4 (core-jvm) relies on the `implements` clause
  generated here.
- Base `.472` is only in Maven Local. `standardToSpineSdk()` declares
  `mavenLocal().includeSpineOnly()` last, so `io.spine` artifacts that no
  remote repository has resolve from Maven Local. CI cannot pass until `.472`
  is published after `base-libraries#978` merges.
- The `(entity)` + App Query combination is already an error: `AddQuerySupport`
  creates the `Query` class through `CreateReservedClass`, and `ReservedName`
  rejects a nested message named `Query`. With `skipQueries()` the entity
  plugin does not generate `Query`, so the combination compiles.
- Signals: commands and events have no `java_multiple_files` rule (a separate
  issue); rejections require `false`, enforced by `checkRejectionConventions()`
  (closed issue #38) through `require(...)`, not `Compilation.error`.

## Plan

- [x] File the issue on `java_multiple_files = true` for commands and events
      (#144).
- [x] Base `2.0.0-SNAPSHOT.472` in `buildSrc/.../dependency/local/Base.kt`.
- [x] `base`: `AppQueries` and `Combined.app_queries` in `settings.proto`;
      `AppQuerySettings : GroupedByFilePatterns<AppQueries>`; `appQueries` and
      `forAppQueries { }` in `CoreJvmCompilerSettings`; specs.
- [x] Module `app-query` (`io.spine.tools.core.jvm.appquery`): `events.proto`,
      `views.proto`, `AppQueryPlugin`, `AppQueryPluginComponent`,
      `QueryFileReaction` (multiple-files rule), `AppQueryDiscovery` (pairs and
      half pairs), `DiscoveredAppQueriesView`, `AppQueryRenderer`,
      `ImplementAppQuery`.
- [x] Wiring: `settings.gradle.kts`, `compiler-plugins`, `gradle-plugin`
      (`CoreJvmCompilerPlugins`, `WriteCompilerPluginsSettings`,
      `CompilerConfigPlugin`) and their specs.
- [x] `PluginTestSetup`: companion plugins in the same pipeline.
- [x] Module `app-query-tests`: `ImplementAppQuerySpec`,
      `SingleFileQueriesErrorSpec`, `DefaultSingleFileQueriesErrorSpec`,
      `QueryWithoutResponseErrorSpec`, `ResponseWithoutQueryErrorSpec`,
      `EntityStateAppQueryErrorSpec`.
- [x] `docs/project.md`: the `app-query` module.
- [x] Tool-time code names newer Base API by string (`QUERIES_FILE_SUFFIX`,
      `APP_QUERY_MESSAGE`); `AppQueryPluginIgTest` runs the real Compiler CLI.
- [x] Version bump via `bump-version`; `./gradlew clean build dokkaGenerate`;
      read the test counts; `pre-pr` with reviewers.
- [x] Reviewers' Should-fix items and nits applied at the owner's request.

## Log

- 2026-12-03 — drafted, awaiting approval.
- 2026-12-03 — owner: query files must set `java_multiple_files = true`; file an
  issue for commands and events; check that rejections enforce `false`. Plan
  revised and approved.
- 2026-12-03 — implemented; `includeFiles` replaces the default pattern, as for
  signals. Copyright headers moved to CodeMatters on the touched files.
  Version bumped to `2.0.0-SNAPSHOT.124`.
- 2026-12-03 — the full build failed the TestKit IgTests with
  `NoSuchFieldError: QUERIES`: consumers' Gradle builds get Base `.470` from
  `compiler-api:.088`, and the Compiler CLI bundles Base `.470` without
  `AppQueryMessage`. Tool-time code now names both by string; the new
  `AppQueryPluginIgTest` fails with `NoClassDefFoundError` on the class literal
  and passes with the fix. Team memory `tool-classpath-carries-upstream-base`.
- 2026-12-03 — `clean build dokkaGenerate --no-build-cache` green: 548 tests,
  0 failures, 1 skipped (`ksp`). Reports regenerated at `.124`.
- 2026-12-03 — owner: apply all review items. Private constants, named
  arguments, `forAppQueries { enabled }` now drops the plugin (tested in
  `CoreJvmPluginSpec`), nested-pair case, doc fixes. Re-reviewed (all APPROVE);
  `clean build dokkaGenerate --no-build-cache` green: 551 tests, 0 failures.
