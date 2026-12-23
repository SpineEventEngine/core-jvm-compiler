---
name: plugin-maven-is-the-portal-upload
description: >-
  `plugin-publish` uploads the `pluginMaven` publication, found by name; keep it in
  `gradle-plugin` and tune it, and try any change to it with
  `publishPlugins --validate-only` forced on, since snapshots never run that task.
metadata:
  type: project
  since: 2026-12-23
---

`com.gradle.plugin-publish` (2.2.1) sends the Gradle Plugin Portal the files of the
publication named `pluginMaven`, which `java-gradle-plugin` creates from the `java`
component. `gradle-plugin/build.gradle.kts` used to remove it in favor of a hand-made
`pluginJar` publication. Maven repositories got the plugin, but `publishPlugins` failed
with `Publication with name 'pluginMaven' not found`. `publishPlugins` is disabled for any
version containing `snapshot`, so the first non-snapshot version, `2.0.0-M1`, was the
first to hit this, at the Portal validation step of `Publish`. Nothing was uploaded.

The module now keeps `pluginMaven`. It publishes the same JAR, POM, and SBOM that
`pluginJar` did: the POM dependencies are replaced by hand, Gradle Module Metadata is
disabled (it would list the module's own dependencies), and the test fixtures variants
are skipped. The sources and Javadoc JARs that `plugin-publish` adds come from the Spine
`sourcesJar()` and `javadocJar()` tasks, registered first so that `plugin-publish` reuses
them. Otherwise the Javadoc JAR would be empty, as `javadoc` is disabled in this module.

**Why:** a `pluginMaven` defect shows up only on a milestone or release publish, when
the version can no longer be changed cheaply.

**How to apply:** don't remove or replace `pluginMaven`; change what it publishes instead.
After touching the publications of `gradle-plugin`, run
`./gradlew :gradle-plugin:publishPlugins --validate-only -x checkCredentials -x test`
with an init script that sets `enabled = true` on `publishPlugins` in
`gradle.projectsEvaluated`. It must stop only at `Missing publishing keys`: only CI has
the keys. `PluginPomSpec` and `PluginMarkerPomSpec` check the generated POMs; also
compare the published files in Maven Local with the previous version's.
