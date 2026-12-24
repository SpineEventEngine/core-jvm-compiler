---
slug: proto-model-module-kind
branch: claude/loving-feistel-1659b8
owner: claude
status: in-review
started: 2026-12-24
related-memories:
  - igtest-stale-plugins
---

## Goal

A module that only declares Protobuf types says so with `spine.coreJvm.protoModel()` instead of
discarding the default module kind with `unsetConvention()`.

## Context

- Issue: core-jvm-compiler#162. Dropping KSP and the Kotlin plugin for this kind is #163.
- `PROTO_MODEL` adds `spine-core` to `api`, or to `implementation` if there is no `api`,
  and `base-testlib` to `testImplementation`.
- The kind needs `base-testlib` `2.0.0-M2-SNAPSHOT.001` or newer, which exposes the JUnit BOM.
  With `2.0.0-M1`, the test classpath of a module does not resolve `junit-jupiter-api`.
- `module.addLibraries = false` turns off both libraries for any kind. It is for the libraries
  that CoreJvm itself uses, and for the modules of CoreJvm. It is documented in KDoc only:
  a user module that needs CoreJvm types would not compile with it.
- An absent kind still adds nothing, because `2.0.0-M1` documents `unsetConvention()`.
  `unsetConvention()` is no longer documented.

## Plan

- [x] Bump the version to `2.0.0-M2-SNAPSHOT.001`.
- [x] Add `ModuleKind.PROTO_MODEL`, `ModuleOptions.addLibraries`, and `protoModel()`.
- [x] Cover them in `ModuleOptionsSpec` and `CoreJvmPluginIgTest`.
- [x] Document the kind in `README.md`.
- [x] `./gradlew build dokkaGenerate`.
- [x] Move to the latest local dependencies. The dogfooded plugin at `M1` makes modules servers
  by default, so the root build script discards the kind.
- [ ] Once this project is built with a plugin that has `addLibraries`, use it in the root
  build script instead of `unsetConvention()`.
- [ ] After the publication, move `base-types`, `change`, `time`, `money`, and the modules of
  `core-jvm` to the new API, each in its own repository.

## Log

- 2026-12-24 — plan approved; the user questioned `addLibraries` in `README.md`, so it is
  left out of there.
