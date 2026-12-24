---
slug: plugin-portal-publication
branch: claude/republish-m1-6a9289
owner: claude
status: in-review
started: 2026-12-23
related-memories:
  - plugin-maven-is-the-portal-upload
---

## Goal

`:gradle-plugin:publishPlugins` uploads the CoreJvm Gradle Plugin to the Gradle Plugin
Portal, so that the re-published `2.0.0-M1` passes the "Validate the publication to the
Gradle Plugin Portal" step of the `Publish` workflow. The Maven coordinates of the plugin
artifact and its marker, and their POM dependencies, stay as the `M1` build produced them.

## Context

- `Publish` run 51453032851 failed before any upload: `publishPlugins --validate-only`
  found no `pluginMaven` publication. `gradle-plugin/build.gradle.kts` removed it in favor
  of its own `pluginJar`, but `plugin-publish` 2.2.1 uploads `pluginMaven` by name.
- `publishPlugins` is disabled for snapshots, so `M1` was the first version to run it.
- SpineEventEngine/validation#352 solved the same problem by keeping and configuring
  `pluginMaven`.
- Version: this PR takes `2.0.0-SNAPSHOT.135`, the snapshot after `.134`, which `master`
  published before `M1`. Once it is merged, the version goes back to `2.0.0-M1` for the
  re-publication (the user's decision).

## Plan

- [x] Bump the version to `2.0.0-SNAPSHOT.135`.
- [x] Drop `pluginJar`; make `pluginMaven` publish the same JAR, POM, and SBOM.
  - Skip the test fixtures variants; no Gradle Module Metadata, as for `pluginJar`.
  - The sources and Javadoc JARs that `plugin-publish` adds come from the Spine tasks.
- [x] Verify: `publishPlugins --validate-only` forced on stops only at the missing keys;
  `build` passes; POMs and artifacts match `M1` in Maven Local.
- [x] Team memory on the Portal upload.
- [x] Dependency reports, `pre-pr`, draft PR (#160).
- [x] Return to `2.0.0-M1`: `IncrementGuard.leavesSnapshotLine()` accepts a milestone over
  any `SNAPSHOT.N` of its release, and `M1` is not in any Maven repository.
- [ ] Re-publish `2.0.0-M1`: the `Publish` run of the merge validates the Portal upload
  with the real keys, then uploads. Delete this file once it succeeds.

## Log

- 2026-12-23 — root cause found; the user chose the next snapshot version for the fix.
- 2026-12-23 — fix committed; `--validate-only` stops at the missing keys; `build` passes;
  the POMs, JAR, and SBOM match the local `M1` build, plus sources and Javadoc JARs.
- 2026-12-24 — #160 merged, `.135` publishing. Back to `M1`: `publishPlugins` runs at `M1`
  without forcing and stops only at the missing keys; `:pluginPortalUploads` lists it;
  the three POMs are identical to the local `M1` ones.
