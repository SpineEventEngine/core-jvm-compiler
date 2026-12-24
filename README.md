# Spine CoreJvm Compiler

[![Ubuntu build][ubuntu-build-badge]][gh-actions]
[![codecov.io][codecov-badge]][codecov-data] &nbsp;
[![license][apache-badge]][apache-license]

The CoreJvm Compiler is the compiler part of the [CoreJvm][core-jvm] library, which is used for
building client and server applications in Java and Kotlin with [Spine Event Engine][spine-site].

It extends the code generated from your Protobuf definitions with the features of CoreJvm.
The code generation is implemented as a set of plugins to the [Spine Compiler][spine-compiler].

The CoreJvm Compiler provides a Gradle plugin, `io.spine.core-jvm`, which adds the compiler
to a Gradle project, along with the CoreJvm library.

## What it does

The CoreJvm Compiler extends the Java code generated for the types declared in `.proto` files:

- **Signals** — makes messages from `commands.proto` files implement `CommandMessage`, from
  `events.proto` files implement `EventMessage`, and from `rejections.proto` files implement
  `RejectionMessage`. File names may have prefixes, as in `task_events.proto`.
  For rejections, it also generates throwable classes.
- **Entities** — makes entity states implement `EntityState` or an interface derived from it,
  such as `ProjectionState`, and generates the API for typed columns and queries.
- **Identifiers** — makes messages whose only field is `string uuid` implement `UuidValue`, and
  adds the `generate()` and `of(String)` factory methods.
- **Comparable messages** — makes messages with the `compare_by` option implement `Comparable`.
- **Marker interfaces** — makes messages implement the interfaces specified in the `is` and
  `every_is` options. For `every_is`, it can also generate the interface.
- **API annotations** — adds `@Internal`, `@Experimental`, `@Beta`, and `@SPI` according to
  the API level options.

For both Java and Kotlin code, it also generates the classes that set up the routing declared
with the `@Route` annotation, and reports incorrectly declared signal handlers at compile time.
These two features require the Kotlin Gradle plugin, even if the module has only Java code.

### Example

Given these Protobuf types:

```protobuf
import "spine/options.proto";

message TaskId {
    string uuid = 1;
}

message Task {
    option (entity).kind = PROJECTION;

    TaskId id = 1;
    string title = 2 [(column) = true];
    bool done = 3 [(column) = true];
}
```

you can generate an identifier and create a type-safe query.

In Kotlin:

```kotlin
val id = TaskId.generate()

val pendingTasks = Task.query()
    .done().isEqualTo(false)
    .build()
```

In Java:

```java
var id = TaskId.generate();

var pendingTasks = Task.query()
        .done().is(false)
        .build();
```

## Usage

The CoreJvm Compiler requires Java 17 or newer.

### Server module

Apply the Gradle plugin in `build.gradle.kts` after the Kotlin plugin, or after the `java` plugin
if the module has no Kotlin code:

```kotlin
plugins {
    kotlin("jvm")
    id("io.spine.core-jvm") version "<version>"
}
```

This is all a server module needs. There is no need to add `java`, because the Kotlin plugin
applies it.

The CoreJvm plugin applies the Protobuf Gradle Plugin, and adds the CoreJvm server library and
its test library to the dependencies. The version of CoreJvm is the one the plugin was built with,
so there is no need to specify it.

To use another version, declare the library, its test library, or both in the `dependencies`
block of the module. The plugin then uses your version instead of its own.
Declaring one of the two does not change the version of the other:

```kotlin
dependencies {
    implementation("io.spine:spine-server:<version>")
    testImplementation("io.spine.tools:server-testlib:<version>")
}
```

The same applies to the libraries of the client and Proto Model modules described below.

### Client module

To add the client library instead of the server one, declare the module as a client:

```kotlin
spine.coreJvm.client()
```

### Proto Model module

Some modules only declare Protobuf types and utilities for them, and are used by servers and
clients alike. For example, such a module may contain the commands, events, and identifiers of
a Bounded Context, or value types shared by several contexts. Declare it as a Proto Model:

```kotlin
spine.coreJvm.protoModel()
```

The plugin adds the CoreJvm core library, which has neither server nor client code, and
the base test library of Spine. If the module applies the `java-library` or Kotlin plugin,
the core library becomes a part of the module API, unless you declare it in `implementation`.

### gRPC services

To generate code for the gRPC services declared in your `.proto` files, enable gRPC:

```kotlin
spine {
    coreJvm {
        grpc {
            enabled = true
        }
    }
}
```

The plugin adds the gRPC libraries that the generated code needs. A transport,
such as `grpc-netty`, is not added.

### Tuning code generation

The `compiler` block customizes the generated code. For example, this makes all messages
declared in the files ending with `documents.proto` implement the `Document` interface
from your code:

```kotlin
spine {
    coreJvm {
        compiler {
            forMessages(by().suffix("documents.proto")) {
                markAs("org.example.Document")
            }
        }
    }
}
```

For all the options, see [`CoreJvmCompilerSettings`][compiler-settings].

## Development

### Environment

The modules in this repository are built with Java 17.

For the versions of other dependencies, refer to the Kotlin source code under
[io.spine.dependency](./buildSrc/src/main/kotlin/io/spine/dependency).

### Testing modules in the project structure

#### Integration testing

Please refer to [TESTING.md](./TESTING.md).

#### Performance testing

This repo includes the `BuildSpeed` submodule with the performance tests for the Spine tools.
The tests are executed in a GH Action. To run the tests locally, launch the `checkPerformance`
Gradle task. The task execution time will be printed to the console, and 
the [journal file](./BuildSpeed/journal.log) will be updated.

[core-jvm]: https://github.com/SpineEventEngine/core-jvm
[spine-site]: https://spine.io/
[spine-compiler]: https://github.com/SpineEventEngine/compiler
[compiler-settings]: base/src/main/kotlin/io/spine/tools/core/jvm/gradle/settings/CoreJvmCompilerSettings.kt

[apache-badge]: https://img.shields.io/badge/license-Apache%20License%202.0-blue.svg?style=flat
[apache-license]: http://www.apache.org/licenses/LICENSE-2.0

[gh-actions]: https://github.com/SpineEventEngine/core-jvm-compiler/actions
[ubuntu-build-badge]: https://github.com/SpineEventEngine/core-jvm-compiler/actions/workflows/build-on-ubuntu.yml/badge.svg

[codecov-badge]: https://codecov.io/github/SpineEventEngine/core-jvm-compiler/coverage.svg?branch=master
[codecov-data]: https://codecov.io/github/SpineEventEngine/core-jvm-compiler?branch=master
