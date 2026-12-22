# Core JVM plugins for the Spine Compiler

[![Ubuntu build][ubuntu-build-badge]][gh-actions]
[![codecov.io][codecov-badge]][codecov-data] &nbsp;
[![license][apache-badge]][apache-license]

This repository hosts the plugins to the Spine Compiler that the Core JVM library offers for
building a client or a server application.

## Adding CoreJvm dependencies

Apply the CoreJvm Gradle plugin after a JVM plugin, and say whether the project is a server or
a client:

```kotlin
plugins {
    kotlin("jvm") version "<Kotlin version>"
    id("io.spine.core-jvm") version "<plugin version>"
}

spine.coreJvm.server() // or `client()`
```

The call adds the server or the client to `implementation`, and the matching test library to
`testImplementation`. Without the call, the plugin adds neither. The calls are the same in Groovy
build scripts.

The plugin selects the version of the library, which differs from the version of the plugin.
To add another artifact of the library, use `libraryVersion`:

```kotlin
dependencies {
    implementation("io.spine:spine-server-otel:${spine.coreJvm.libraryVersion}")
}
```

To use another version of the library, replace it for every artifact of the library that the project
uses. Extend the list below if you add other artifacts:

```kotlin
val coreJvmArtifacts = setOf(
    "spine-core", "spine-client", "spine-server", "spine-server-otel",
    "core-testlib", "client-testlib", "server-testlib"
)
configurations.all {
    resolutionStrategy.eachDependency {
        if (requested.name in coreJvmArtifacts) {
            useVersion("<CoreJvm version>")
        }
    }
}
```

An older version of the server may turn off the compile-time check of receptors.

The plugin adds the Maven repositories with Spine artifacts to the project. If the settings file
sets `repositoriesMode` to a value other than `PREFER_PROJECT`, declare the repositories in
the `dependencyResolutionManagement` block instead.

## Environment

The modules in this repository are built with Java 17.

For the versions of other dependencies, refer to the Kotlin source code under
[io.spine.dependency](./buildSrc/src/main/kotlin/io/spine/dependency).

## Testing modules in the project structure

### Integration testing

Please refer to [TESTING.md](./TESTING.md).

### Performance testing

This repo includes the `BuildSpeed` submodule with the performance tests for the Spine tools.
The tests are executed in a GH Action. To run the tests locally, launch the `checkPerformance`
Gradle task. The task execution time will be printed to the console, and 
the [journal file](./BuildSpeed/journal.log) will be updated.


[apache-badge]: https://img.shields.io/badge/license-Apache%20License%202.0-blue.svg?style=flat
[apache-license]: http://www.apache.org/licenses/LICENSE-2.0

[gh-actions]: https://github.com/SpineEventEngine/core-jvm-compiler/actions
[ubuntu-build-badge]: https://github.com/SpineEventEngine/core-jvm-compiler/actions/workflows/build-on-ubuntu.yml/badge.svg

[codecov-badge]: https://codecov.io/github/SpineEventEngine/core-jvm-compiler/coverage.svg?branch=master
[codecov-data]: https://codecov.io/github/SpineEventEngine/core-jvm-compiler?branch=master
