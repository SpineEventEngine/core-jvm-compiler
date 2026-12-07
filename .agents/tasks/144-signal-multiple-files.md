---
slug: 144-signal-multiple-files
branch: claude/issue-144-fix-80879a
owner: claude
status: in-progress
started: 2026-12-04
related-memories:
  - one-pipeline-run-per-spec-class
  - prototap-build-cache
---

## Goal

A file matching the command or event file patterns (by default, a name ending
with `commands.proto` or `events.proto`) must set `java_multiple_files = true`.
Otherwise, the compilation fails with a `Compilation.error` that names the file,
points at the `java_multiple_files` option when the file sets it (or at `1:1`
when it does not), and says how to fix the file. Rejections keep the opposite
rule, enforced by `checkRejectionConventions()`.

## Context

- Issue `SpineEventEngine/core-jvm-compiler#144`, filed from the App Query
  plugin work. Based on `claude/app-query-plugin-e5122f` (version `.124`).
- `QueryMultipleFilesReaction` (module `app-query`) already enforces the same
  rule for query files from a `Reaction<FileEntered>`: it asks to change the
  option when the file sets it, and to add it otherwise.
- `SignalDiscovery` matches commands and events by file pattern only; their Java
  classes become nested in the outer class when the option is not `true`.
- All command and event files in this repo (20, incl. `tests/`) already set
  `java_multiple_files = true`. Per the issue, so do all 234 in `core-jvm`,
  `core-jvm-compiler`, and `validation`.
- `signal` and `app-query` both depend on `:base`.

## Plan

- [x] `base`: `JavaMultipleFiles.kt` in `io.spine.tools.core.jvm` with
      `@Internal public fun ProtoFileHeader.checkJavaMultipleFiles(kind, reason)`,
      moved from `QueryMultipleFilesReaction` (same span and fix logic, same
      wording). The assertion `shouldReportSingleFile(place, kind, reason, fix)`
      and the fix constants live in `base` test fixtures, used by both test
      modules.
- [x] `app-query`: `QueryMultipleFilesReaction` calls the shared check;
      message text unchanged, so the existing query error specs pin the
      refactoring.
- [x] `signal`: `SignalMultipleFilesReaction : Reaction<FileEntered>` checks
      files matching `commands` or `events` patterns;
      `Signals.match(file: File)`; register in `SignalPlugin`.
- [x] `signal-tests` fixtures: `single_file_commands.proto`
      (`java_multiple_files = false`) and `default_single_file_events.proto`
      (option absent); exclude both in `SignalPluginTestSetup.defaultExclusions()`
      and keep `SignalDiscoverySpec` from expecting their types.
- [x] Specs (one pipeline run per class): `SingleFileCommandsErrorSpec`
      (points at the option, asks to change it) and
      `DefaultSingleFileEventsErrorSpec` (points at `1:1`, asks to add it).
- [x] `docs/project.md`: the `signal` bullet states the rule.
- [x] Version `.124` → `.125` via `bump-version`; build
      `./gradlew clean build dokkaGenerate`; read test counts; reviewers.

## Log

- 2026-12-04 — drafted, awaiting approval.
- 2026-12-04 — approved, executing.
- 2026-12-04 — both new specs failed with "nothing was thrown" before
  `SignalMultipleFilesReaction` existed, and pass with it;
  `SignalDiscoverySpec` skips the excluded fixture files. `:signal-tests:test`
  31 tests, `:app-query-tests:test` 11 tests, 0 failures: the query error specs
  pin the extracted message.
- 2026-12-04 — version bumped to `.125` (+1: earlier `java_multiple_files` errors
  for entity states and queries were +1 bumps too). CodeMatters headers on
  `SignalDiscovery.kt` and `SignalPlugin.kt`.
- 2026-12-04 — `clean build dokkaGenerate --no-build-cache` green: 553 tests,
  0 failures, 1 skipped (`ksp`). Reviewers: docs, Spine rules, Kotlin — all
  APPROVE. Applied: header receiver instead of `FileEntered`, `kind` and
  `checkJavaMultipleFiles` names, `@Internal`, precondition and stop-the-build
  KDoc with an example, `when`, the `reason` sentence pinned in tests, shared
  test assertion in `base`, negative assertions, separate excluded types and
  files in `SignalDiscoverySpec`. Not applied: the duplicated matcher in
  `CommandTargetReaction` (also guards `settingsAvailable()`; predates this).
- 2026-12-04 — PR 146 opened against `master`. Owner: `SignalFileReaction` is
  too generic; renamed to `SignalMultipleFilesReaction`, and `QueryFileReaction`
  to `QueryMultipleFilesReaction` to match.
