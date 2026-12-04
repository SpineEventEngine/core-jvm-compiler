---
name: tool-classpath-carries-upstream-base
description: Code that runs at tool time (Gradle plugins, Compiler plugins) sees the Base that upstream tools bring, not `Base.kt`; refer to newer Base API by name, not by class reference.
metadata:
  type: project
  since: 2026-12-03
---

`Base.kt` sets the Base version of this repo's own compile and test classpath only.
At tool time a consumer's build runs our code with the Base of upstream tools:
the Gradle plugin classpath gets `spine-base` transitively from `compiler-api`
(the fat JAR's POM neither bundles nor declares Base), and the Compiler CLI runs
with the Base classes bundled in `compiler-cli-all`. Both lag behind a fresh
Base bump, so a new constant or class used at tool time fails with
`NoSuchFieldError` or `NoClassDefFoundError` in consumer builds.

**Why:** Application Queries used `MessageFile.QUERIES` in `AppQuerySettings`
and `AppQueryMessage::class` in `ImplementAppQuery` against Base `.472`, while
Compiler `.088` brought Base `.470` (the versions at the time). The in-process
`PluginTestSetup` specs ran on the repo's `.472` and passed; only the TestKit
IgTests (`gradle-plugin`, `annotation`, `signal`) caught it, and nothing covered
the CLI side.

**How to apply:** In code that runs in Gradle or in the Compiler, name the newer
Base API by a string (a suffix literal, a canonical class name) and check the
string against the real API in tests, whose classpath has the new Base. Generated
code may reference the new API freely: only the consumer's compile classpath needs
it. Cover a new Compiler plugin with an IgTest that runs `launchSpineCompiler` or
`compileJava`. A scoped build that skips the IgTests proves nothing here.

Related: [[igtest-stale-plugins]], [[one-pipeline-run-per-spec-class]]
