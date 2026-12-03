---
slug: 140-deprecated-visibility-warning
branch: claude/core-jvm-compiler-issue-140-66ebb2
owner: claude
status: in-review
started: 2026-12-02
---

## Goal

The `entity` plugin prints a build warning for each entity state whose `(entity).visibility` is
`NONE`, `SUBSCRIBE`, `QUERY`, or `FULL`. The warning names the message and the value, says that
`visibility` is deprecated, and gives the context-aware advice from issue #140, so that following
it keeps the internal status of the state.

## Context

- Issue: https://github.com/SpineEventEngine/core-jvm-compiler/issues/140 (rewritten 2026-12-02).
- SpineEventEngine/base-libraries#976 deprecates `(entity).visibility`. Base's
  `Descriptor.isEffectivelyInternal()` applies the first rule that matches:
  `(internal_type)`, then the deprecated visibility (`NONE` internal; `SUBSCRIBE`/`QUERY`/`FULL`
  not internal; `DEFAULT` no effect), then `(internal_all)`, otherwise not internal.
- The user chose the context-aware advice over a fixed mapping (2026-12-02).
- The `NONE`…`FULL` constants exist with the same numbers in Base `.467`, so the code builds
  against the current Base. Base `.470` and the core-jvm release of
  SpineEventEngine/core-jvm#1769 come in a later bump, before the merge: with today's runtime,
  the advice to remove `FULL` from an aggregate state would make it `NONE` again.
- #141 (`@Internal` for internal entity states) is closed; the `annotation` module is unchanged.

## Plan

- [x] `entity`: new `DeprecatedVisibility.kt`.
  - Read the `EntityOption` of the state (`findOption<EntityOption>()`), its `(internal_type)`,
    and the `(internal_all)` of its file (`typeSystem.findMessage(name)?.second`). Match the two options by
    the name and number of `OptionsProto.internalType` / `OptionsProto.internalAll`.
  - Every warning starts with: ``The message `X` sets `(entity).visibility` to `V`.
    The `(entity).visibility` option is deprecated: please use the `(internal_type)` or
    `(internal_all)` option instead.`` (asked by the user on plan review).
  - A pure function picks the advice that follows:

    | The message has                                      | Advice                                   |
    |------------------------------------------------------|------------------------------------------|
    | `(internal_type)` set, to any value                  | No effect. Remove `visibility`.          |
    | `NONE`, file `(internal_all) = true`                 | Already internal. Remove `visibility`.   |
    | `NONE`, otherwise                                    | Use `option (internal_type) = true;`.    |
    | `SUBSCRIBE`/`QUERY`/`FULL`, file `(internal_all) = true` | Use `option (internal_type) = false;`. |
    | `SUBSCRIBE`/`QUERY`/`FULL`, otherwise                | Remove `visibility`.                     |

    For `SUBSCRIBE` and `QUERY`, when the state ends up not internal, add that such a state can
    be both subscribed to and queried.
  - `Compilation.warning()` at the span of the `(entity)` option, or at the message declaration
    when the option has no span (`option (entity).visibility = FULL;` gives none).
- [x] `EntityDiscovery` calls the check after its two error checks; its KDoc mentions the warning.
- [x] `entity-tests` fixtures: `deprecated_visibility.proto` (no `(internal_all)`) and
      `deprecated_visibility_internal_all.proto` (`(internal_all) = true`), one entity state
      per table row, plus `SUBSCRIBE`, `QUERY`, and `DEFAULT` (no warning) cases, and both the
      option-literal and the field forms of the option.
- [x] `DeprecatedVisibilitySpec` in `entity-tests`: one pipeline run over the two fixture files
      inside `tapConsole`; one test per row, the `SUBSCRIBE`/`QUERY` note, no warning for
      `DEFAULT`, and both locations (option and message).
- [x] Bump `version.gradle.kts` to `.122` (version gate; not committed); copyright headers.
- [x] `./gradlew build` and `dokkaGenerate`; `kotlin-engineer`, `spine-code-review`, and
      `review-docs` reviews.
- [x] Bump Base to `.470`; add `@Suppress("DEPRECATION")` with a reason where the plugin reads
      the `Visibility` values.
- [x] Bump CoreJvm to the version with SpineEventEngine/core-jvm#1769: `.881`, published to
      the Spine snapshot repository from core-jvm `master` after #1769 was merged (2026-12-03).
      It replaces `.870`, which was only in Maven Local.
- [x] Bump Compiler to a version whose CLI bundles core-jvm with SpineEventEngine/core-jvm#1769.
      The plugins run on the core-jvm inside the CLI (`providedByCli`), not on `CoreJvm.version`.
      Done with `.088`, published to the Spine snapshot repository from Compiler `master` after
      SpineEventEngine/compiler#106 was merged (2026-12-03); its CLI bundles core-jvm `.881`
      and Base `.470`.
- [x] Then drop `visibility: FULL` from `annotation/.../outer_class_annotations.proto`. Not before:
    `ProtoAnnotator` queries `OuterClassAnnotations` through `Stand`. With core-jvm `.840` in the
    CLI of Compiler `.087`, a process manager state without `FULL` is not queryable: with CoreJvm
    `.870`, the in-process `annotation-tests` pass, but the nested builds of the `annotation` and
    `signal` tests fail with `UnsupportedRequestException`.

## Log

- 2026-12-02 — drafted, awaiting approval.
- 2026-12-02 — approved with the deprecation sentence in every warning; executing.
- 2026-12-02 — dropping `visibility: FULL` broke `annotation-tests`; reverted and moved to
  the core-jvm bump step.
- 2026-12-02 — review fixes: exhaustive `when` over the visibility, `checkNotNull` on the file
  header, Compiler's `Option.boolValue`; `SUBSCRIBE` in an `(internal_all)` file covered; the
  fixture files added to `defaultExclusions` so other specs don't print the warnings.
- 2026-12-02 — `clean build dokkaGenerate` green (528 tests); committed, not yet pushed.
- 2026-12-02 — draft PR #142 opened. Base bumped to `.470` (the remote artifact: a cached miss had
  first resolved a stale Maven Local copy); 528 tests green. Waiting for the core-jvm session
  to publish its version locally.
- 2026-12-02 — CoreJvm bumped to `.870` from Maven Local; 528 tests green. Dropping `FULL` failed
  the nested builds, which run on the CLI's core-jvm `.840`; reverted. A separate session
  builds a Compiler with core-jvm `.870` in its CLI.
- 2026-12-02 — Compiler bumped to `.088` (Maven Local); `visibility: FULL` dropped from
  `outer_class_annotations.proto`. `clean build dokkaGenerate` green with 528 tests and
  `integrationTests`; the nested builds run the `.088` CLI.
- 2026-12-02 — the Compiler session dropped `(entity).visibility` from its test protos and
  republished `.088` from `60c7e299a24` (no class changes); `clean build dokkaGenerate` green
  with 528 tests and `integrationTests`.
- 2026-12-03 — SpineEventEngine/core-jvm#1769 merged; core-jvm `.881` is in the remote
  repository. The Compiler session moved to it and republished `.088` from `1135adb8be`.
  CoreJvm bumped to `.881`.
- 2026-12-03 — SpineEventEngine/compiler#106 merged; Compiler `.088` is in the remote
  repository, so every pinned dependency is released.
- 2026-12-03 — review: a `QUERY` state with `(internal_type) = false` added to the fixtures, so
  a test checks the subscribe-and-query note when `(internal_type)` keeps a state public.
