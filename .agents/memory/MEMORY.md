# Team memory index

One line per memory. Scan at the start of every session.
See [README.md](README.md) for the format and routing rules.

## Feedback (validated patterns & corrections)

- [copilot-review-request](feedback/copilot-review-request.md) — GraphQL `requestReviews` with `botIds: ["BOT_kgDOCnlnWA"]`; REST endpoint silently no-ops on re-requests.
- [no-issue-references-in-code](feedback/no-issue-references-in-code.md) — Don't put issue/PR refs in code (comments, KDoc, fixtures); cross-link the issue and PR instead.
- [no-gradle-kotlin-dsl-task-delegates](feedback/no-gradle-kotlin-dsl-task-delegates.md) — `by tasks.registering`/`by creating` are deprecated in Gradle 9; use `tasks.register("name")` and check build-logic diffs with `--warning-mode all`.

## Project (durable context & rationale)

- [windows-ci-needs-real-symlinks](project/windows-ci-needs-real-symlinks.md) — `tests/` build needs git symlinks checked out natively; never set `core.symlinks false` in Windows CI.
- [buildspeed-kgp-version-skew](project/buildspeed-kgp-version-skew.md) — `checkPerformance` runs current Spine plugins under BuildSpeed's own pinned KGP; on `NoSuchMethodError` for a KGP API, bump `kotlinVersion` in BuildSpeed's `buildSrc`.
- [plugin-maven-is-the-portal-upload](project/plugin-maven-is-the-portal-upload.md) — `plugin-publish` uploads `pluginMaven` by name; keep and tune it in `gradle-plugin`, and try changes with `publishPlugins --validate-only` forced on (snapshots skip it).
- [prototap-build-cache](project/prototap-build-cache.md) — Build-cache hits on `*-tests` protoc tasks drop the ProtoTap capture; rerun with `--no-build-cache` when `prototap/CodeGeneratorRequest.binpb` is missing.
- [igtest-stale-plugins](project/igtest-stale-plugins.md) — IgTests can silently run previously published (or a sibling branch's same-version) plugins; clear stale artifact meta (`writeArtifactMeta --rerun`), build cache, and warm daemons, and checksum the Maven Local jar before trusting results.
- [igtest-maven-local-priority](project/igtest-maven-local-priority.md) — The filtered `mavenLocal()` must be declared first in `tests/build.gradle.kts`; a settings-level `beforeProject` hook lands last for every subproject.
- [gradle-needs-utf8-locale](project/gradle-needs-utf8-locale.md) — Run Gradle with `LC_ALL=C.UTF-8`; the default POSIX locale makes `sun.jnu.encoding` ASCII and breaks expansion of dependency jars with non-ASCII entries (e.g. KSP).
- [projectbuilder-in-memory-caches](project/projectbuilder-in-memory-caches.md) — ProjectBuilder never reuses the Gradle dependency cache (TestInMemoryCacheFactory); keep stub projects offline and feed them via `stubRepoDeps`/`prepareStubRepo`, else Maven Central 429-blocks the machine.
- [config-owned-buildsrc-reverts](project/config-owned-buildsrc-reverts.md) — `./config/pull` re-copies `buildSrc/` and reverts local edits; never depend on members added to a config-owned dependency object, and re-check `buildSrc/` diffs after every pull.
- [gradle-cache-pom-only-mid-publish](project/gradle-cache-pom-only-mid-publish.md) — Resolving a Spine artifact mid-publish caches a POM-only descriptor (`.pom`, no `.module`); `checker-qual` then fails `verifyBundledPackages`. Fix with `--refresh-dependencies`.
- [copyright-header-migration](project/copyright-header-migration.md) — Headers migrating `TeamDev` -> `CodeMatters, Lda.`; `config` first, other repos via `summit` waves — intentional, don't flag or revert.
- [spine-json-needs-task-action-classloader](project/spine-json-needs-task-action-classloader.md) — `toJson()` fails in input providers (Gradle's context class loader can't see `desc.ref`); keep inputs as protos, render JSON in the task action.
- [one-pipeline-run-per-spec-class](project/one-pipeline-run-per-spec-class.md) — A `PluginTestSetup` spec can call `runPipeline` only once per class; the backend broker closes after a run, so a second call throws "FilterChain is already closed".
- [tool-classpath-carries-upstream-base](project/tool-classpath-carries-upstream-base.md) — Gradle and Compiler plugins run with the Base of upstream tools, not `Base.kt`; name newer Base API by string at tool time and cover new plugins with an IgTest.
- [which-fixer applied](which-fixer-applied.md) — bulk sweep done; skill now runs in incremental mode.

## Reference (external systems)

- [cache-warm-window](reference/cache-warm-window.md) — How prompt cache entries are shared between sibling-repo sessions and how to maximise overlap.
- [anthropic-api-caching](reference/anthropic-api-caching.md) — Pattern and pricing for adding prompt caching to any direct Anthropic API call.
