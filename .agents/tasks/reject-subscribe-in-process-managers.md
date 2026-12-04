---
slug: reject-subscribe-in-process-managers
branch: claude/subscribe-annotation-processmanager-74a08a
owner: claude
status: in-review
started: 2026-12-04
---

## Goal

Compilation of a project with the CoreJvm Gradle Plugin fails when a receptor is
placed where the runtime never calls it, in Java or Kotlin code:

1. **Unread receptor**: a function annotated with `@Assign`, `@React`, `@Command`,
   or `@Subscribe` is declared in a class of a handler kind that does not read
   this annotation (e.g. `@Subscribe` in a process manager). Reported at the function.
2. **Inherited receptor**: a concrete class of a handler kind inherits a method
   carrying an annotation the kind reads, and does not declare an override with
   the same annotation. Reported at the class.

Both are suppressed with `@Suppress("MisplacedReceptor")` or
`@SuppressWarnings("MisplacedReceptor")` on the function, an enclosing class,
or the file.

The kinds and the message texts come from `io.spine.server.model.HandlerKind`
in core-jvm, shared with the runtime check, so both report the same text.

## Context

- The first version of this PR checked only `@Subscribe` in process managers
  and aggregates (`bebb647539`). The owner chose to widen it to all handler
  kinds, through the API shared with core-jvm.
- The runtime counterpart (`MisplacedReceptorError`) and `HandlerKind` are added
  in core-jvm by a separate session. The agreed `HandlerKind`:
  - an enum of `AGGREGATE`, `PROCESS_MANAGER`, `PROJECTION`, `EVENT_REACTOR`,
    `EVENT_SUBSCRIBER`, `COMMAND_ASSIGNEE`, `COMMANDER`, with `baseClass`
    and `receptors`. The kinds are disjoint: no base class derives from another;
  - `reads(annotation)`, `unreadReceptor(method, annotation, noun)`,
    `inheritedReceptor(method, annotation, handlerClass, noun)`, where `method`
    and `handlerClass` are ready backticked references;
  - `receptorAnnotations`, `of(cls)`, `SUPPRESSION_ID = "MisplacedReceptor"`.
- Rule 2 as the runtime applies it: only concrete classes are checked. A candidate
  is a superclass method carrying an annotation the kind reads. It is fine only
  if the class itself declares an override with the same annotation. Private and
  static methods cannot be overridden. A method with only `@ContractFor` is not a
  candidate. Interfaces are not walked.
- The only KSP processor shipped by this repo lives in the `routing` module.
  It is packed into the `core-jvm-gradle-plugin` JAR, which `RoutingPlugin`
  (always applied by `CoreJvmPlugin`) adds to every `ksp*` configuration.
  A separate module would bring its own `META-INF/services/...SymbolProcessorProvider`,
  which the `zipTree` merge of the plugin JAR does not combine; in one module,
  AutoService lists both providers in one file.
- core-jvm builds with this compiler. Its negative fixtures carry the
  suppression, so they keep compiling and still test the runtime check.

## Plan

- [x] `@Subscribe` check for process managers and aggregates, tests, docs,
  version `2.0.0-SNAPSHOT.125`, dependency reports, reviews (committed).
- [x] `RouteProcessor` migrated to the KSP `apiFeatures` (committed).
- [x] core-jvm publishes `HandlerKind` to Maven Local (`2.0.0-SNAPSHOT.884`).
- [x] `git mv` `SubscribeProcessor*` → `ReceptorPlacementProcessor*` (main and spec).
- [x] Rule 1 for every kind via `HandlerKind`; drop `NonSubscribing` and own wording.
- [x] Rule 2 (`InheritedReceptors`): walk the superclass chain up to the kind's
  base class; match overrides with `Resolver.overrides()`; report the most
  derived candidate once; pending classes with unresolved supertypes go to the
  next round. A closer candidate hides a farther one only for the annotations
  both carry, as the runtime does.
- [x] Suppression: `KSAnnotated.isSuppressed()` (`Suppression.kt`).
- [x] Method references: `` `com.acme.Process.on(Event)` `` (class, name,
  simple parameter type names joined by `Diags.join`), close to the runtime's
  `Method.reference()`; nested classes use dots, type variables stay as declared.
- [x] Tests (`ReceptorPlacementProcessorSpec`), `docs/project.md`.
  The tests pin the texts of `HandlerKind`, including "do not react to events",
  as agreed with core-jvm.
- [x] Bump `CoreJvm.version` to `2.0.0-SNAPSHOT.884` (Maven Local only for now);
  `:routing:test` and `:routing-tests:build` green.
- [x] `./gradlew build dokkaGenerate` green; dependency reports regenerated
  (core-jvm `.884` also brings `spine-time` `.255` and `base-testlib` `.218`).
- [x] Pre-PR reviewers: `spine-code-review`, `review-docs`, `kotlin-engineer`.
  Applied: named arguments for `HandlerKind` texts, annotations matched by the
  resolved type (an import alias no longer breaks rule 2), type-alias
  superclasses, per-annotation deduplication, `canonicalName`, KDoc fixes.
  Added cases: multi-round (generated superclass), nested class, object,
  sealed class, import alias, type alias, narrower overload. 62 routing tests.
- [x] Incremental KSP verified in `routing-tests`: changing only a base class
  re-checks the unchanged subclass (temporary fixtures, removed afterwards).
- [ ] Commit — awaiting the owner.
- [ ] Draft PR until core-jvm publishes `.884`; merge `master` on request.

## Log

- 2026-12-04 — drafted, approved, executing
- 2026-12-04 — `@Subscribe` check and `RouteProcessor` migration committed
- 2026-12-04 — scope widened by the owner to all handler kinds via `HandlerKind`;
  plan approved; waiting for core-jvm to publish `HandlerKind`
- 2026-12-04 — processor and spec written against the agreed `HandlerKind`
  signatures and texts; compiling waits for the Maven Local version
- 2026-12-04 — built against `.884`; full `build dokkaGenerate` green;
  review fixes applied; 62 routing tests green
