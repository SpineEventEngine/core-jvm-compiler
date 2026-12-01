---
name: gradle-cache-pom-only-mid-publish
description: Resolving a Spine artifact while it is still being published caches a POM-only descriptor; `checker-qual` then leaks into the `compiler-plugins` fat JAR. Fix with `--refresh-dependencies`.
metadata:
  type: project
  since: 2026-12-01
---

Spine modules publish Gradle Module Metadata (`.module`), and their POMs
carry the `published-with-gradle-metadata` marker. If Gradle resolves a
version in the seconds between the POM upload and the `.module` upload, it
falls back to POM semantics and caches that descriptor in the shared
`~/.gradle/caches` for every later build on the machine. Under POM
semantics, `compile`-scoped deps that the `.module` keeps API-only land on
the runtime classpath. For `spine-base`, that is `checker-qual`: it is
absent from the Compiler CLI, so `providedByCli` keeps it, and
`:compiler-plugins:verifyBundledPackages` fails with ~416
`org/checkerframework/**` class files "outside the expected packages".

**Why:** on 2026-12-01 the `spine-base` `.467` POM was cached at 18:18:37
UTC; the registry finished publishing at 18:18:39. Base `.466` and `.467`
had identical POMs and `.module` files. `spine-time` and `spine-time-java`
`.253` were poisoned the same way.

**How to apply:** when a new `local/` bump makes a guard or the classpath
change in ways the upstream diff cannot explain, check the Gradle cache
first. A Spine artifact whose
`files-2.1/<group>/<artifact>/<version>/` has a `.pom` but no `.module`,
while the registry serves one, is poisoned. Re-resolve with
`./gradlew --refresh-dependencies <task>`; do not delete cache directories
by hand. The license-report tasks stay `UP-TO-DATE` through the refresh,
so `docs/dependencies/dependencies.md` keeps the poisoned entries (extra
`checker-qual` and `error_prone_type_annotations` sections). Invalidate
them with `./gradlew generateLicenseReport --rerun mergeAllLicenseReports
--rerun`, then run `./gradlew build` and commit the report *it* writes. The
standalone run alone is not enough: it covers fewer configurations than a
full build and drops legitimate entries (old `kotlin-stdlib`, coroutines).
Fat JARs (`compiler-cli-all`, `core-jvm-plugins`,
`core-jvm-gradle-plugin`) and the repackaged `intellij-platform*` artifacts
legitimately ship without a `.module`.

Related: [[igtest-stale-plugins]], [[config-owned-buildsrc-reverts]].
