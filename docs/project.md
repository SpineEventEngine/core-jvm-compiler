# Project: Core JVM Compiler Plugins

## Overview

This repository hosts the plugins to the Spine Compiler that the Core JVM
library offers for building client and server applications. The plugins
enrich the Java/Kotlin code generated from Protobuf definitions with
Core-JVM-specific features: signal interfaces, entity columns and queries,
rejection throwables, UUID values, comparators, message-group markers,
and command/event routing.

## Architecture

**Role**: A collection of Gradle plugins and Spine Compiler plugins,
published under `io.spine.tools` as a thin Gradle-plugin JAR
(`core-jvm-gradle-plugin`) plus a single fat JAR (`core-jvm-plugins`)
bundling the Compiler plugins.

The repo is a multi-module Gradle build
(`rootProject.name = "core-jvm-compiler"`) with these modules:

- `gradle-plugin` — the entry point: `CoreJvmPlugin` (Gradle plugin
  `io.spine.core-jvm`) applies the Protobuf plugin and wires all feature
  plugins into the Spine Compiler via `CompilerConfigPlugin`.
- `compiler-plugins` — assembles the fat JAR bundling the Spine Compiler
  plugins from the feature modules; `CompilerConfigPlugin` adds it to
  the Compiler classpath. The POM of `gradle-plugin` depends on it.
- `base` — shared infrastructure: compiler settings DSL
  (`CoreJvmCompilerSettings`), Gradle extensions, the DSL for adding
  CoreJvm dependencies (`CoreJvmOptions`), and `testFixtures` used by
  feature-module tests.
- `annotation` — generates Spine API-level annotations
  (`@Internal`, `@SPI`, `@Beta`, `@Experimental`).
- `entity` — entity state code generation (columns, queries).
- `signal` — events, commands, and rejections; includes the rejection
  throwable codegen (`RThrowablePlugin`). Files of commands and events
  must set `java_multiple_files = true`; files of rejections must not.
- `marker` — interfaces for the `is`/`every_is` Protobuf options.
- `message-group` — code generation for message groups.
- `uuid` — conveniences for `UuidValue` messages.
- `comparable` — `Comparable` implementations from the `compare_by`
  option.
- `app-query` — Application Queries: the `Query` message of a top-level
  message nesting `Query` and `Response` in a `*queries.proto` file
  implements `AppQueryMessage`; such files must set
  `java_multiple_files = true`.
- `grpc` — gRPC/Kotlin codegen configuration.
- `ksp` — Kotlin Symbol Processing infrastructure shared by KSP-based
  plugins.
- `routing` — command/event routing via a KSP processor; extends the `ksp`
  infrastructure. Also hosts the KSP check that rejects receptors the runtime
  would reject: methods with several receptor annotations, those which cannot
  be receptors, such as `@Subscribe` functions in process managers, static
  methods, property accessors, and methods of abstract classes and interfaces,
  those inherited without an override, those returning the deprecated
  `Nothing` or `DoNothing`, those declaring type parameters or parameters with
  default values, those with wrong parameters, results, or exceptions, and
  `protected` ones that break the contract of a superclass. Among the
  receptors of a class, it rejects `@Where` filters on receptors of commands
  and entity states, duplicate receptors of the same messages, and filters of
  the same message type by different fields. The check also covers the
  members a handler class gets from its supertypes: those of interfaces and
  library superclasses are reported at the handler class. An access modifier
  that the runtime does not recommend is a warning. The check shares the rules and the
  messages with the runtime through `@Receptors`,
  `MisplacedReceptorAnnotations`, `DeprecatedResults`, `ReceptorRules`, and
  `SignatureTexts` of the CoreJvm server. Each error names the error the class
  would fail with at runtime, such as `MisplacedReceptorAnnotationError` or
  `DuplicateReceptorError`. An error about a property accessor refers to
  the documentation of the annotation instead of naming a runtime error.
  A subscriber of an internal entity state of another Bounded Context
  (`InsufficientVisibilityError`) is left to the runtime, which knows
  the contexts. Three rules are stricter than the runtime:
  an accessor of any property in the sources may not have a receptor annotation,
  even where the runtime does not see it, such as an accessor of a `@JvmField`
  property or of a class that is not a handler, and this is the only problem
  reported for an accessor;
  a receptor may not take or return a Kotlin value class, even one wrapping a
  signal, so that its contract is visible in its signature; and a method
  marked with `@ContractFor` may not declare parameters with default values,
  which its overrides would never use.
- `*-tests` — paired test-only modules for feature modules. They exist
  because tests need vanilla (non-enhanced) Protobuf code; see
  [`TESTING.md`](../TESTING.md) for the rationale.

The `tests/` directory is a separate Gradle build running integration
tests against locally published artifacts. The `BuildSpeed` submodule
hosts build-performance tests executed on pull requests.

Read [`.agents/guidelines/jvm-project.md`](../.agents/guidelines/jvm-project.md) for build stack,
coding style, tests, and versioning.
