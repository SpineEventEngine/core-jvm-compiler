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

1. **Unsupported receptor**: a function annotated with `@Assign`, `@React`, `@Command`,
   or `@Subscribe` is declared in a handler class whose base class does not support
   this annotation (e.g. `@Subscribe` in a process manager). Reported at the function.
2. **Inherited receptor**: a concrete handler class inherits a method carrying
   an annotation its base class lists, from a superclass or an interface,
   and does not declare an override with the same annotation. Reported at the class.

The base class of a handler class is the nearest class, starting with the class
itself, which declares `@Receptors` (core-jvm). An interface has no base class,
so an interface method with an annotation that the base class of an implementing
class does not list is reported at that class, too.

Both are suppressed with `@Suppress("MisplacedReceptor")` or
`@SuppressWarnings("MisplacedReceptor")` on the function, an enclosing class,
or the file.

The receptors of each base class come from `@Receptors`, and the message texts from
`MisplacedReceptors` in core-jvm (`io.spine.server.model`), shared with the runtime
check, so both report the same text. The processor loads the base class by name
(approved by the owner), since the texts take a `Class`.

## Context

- The first version of this PR checked only `@Subscribe` in process managers
  and aggregates (`bebb647539`). The owner chose to widen it to all handler
  classes, through the API shared with core-jvm.
- The runtime counterpart (`MisplacedReceptorError`) and the shared API are added
  in core-jvm (SpineEventEngine/core-jvm#1780), package `io.spine.server.model`.
  After two redesigns by the owner (an enum, then a `HandlerKind` annotation),
  the API is:
  - `@Receptors(vararg value: KClass<out Annotation>)` on the seven handler base
    classes, and `Receptors.all`, the four receptor annotations. The base classes
    do not derive from one another;
  - `unsupportedReceptor(baseClass, method, annotation, noun)` (`unreadReceptor()`
    before `.890`, SpineEventEngine/core-jvm#1782) and
    `inheritedReceptor(baseClass, method, annotation, handlerClass, noun)`
    (facade `MisplacedReceptors`), and `handlerClassNoun(baseClass)` (facade
    `HandlerClasses`). `method` and `handlerClass` are ready backticked
    references; `noun` is `MethodNoun.KOTLIN` or `MethodNoun.JAVA`;
  - `MisplacedReceptorError.SUPPRESSION_ID = "MisplacedReceptor"`;
  - No "kind" in the names, at the owner's request; message processing is
    "handling".
- Rule 2 as the runtime applies it: only concrete classes are checked. A candidate
  is a superclass method carrying an annotation the base class lists. It is fine only
  if the class itself declares an override with the same annotation. Private and
  static methods cannot be overridden. A method with only `@ContractFor` is not a
  candidate.
- Interfaces (agreed with core-jvm later, "option B"): the interfaces implemented
  by the class or by its superclasses below the base class are walked,
  through superinterfaces. Both rules apply to their methods, and an
  implementation in a superclass does not count as an override. Interfaces
  implemented only by the base class or its ancestors are not walked.
  All interface findings are reported at the concrete class.
- The inherited text says "declared in a supertype of" and advises to override
  the method, "or move it there if it cannot be overridden".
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
- [x] Committed (`d24f982446`).
- [x] Interfaces walked in `InheritedReceptors` (`interfaces()` in
  `DeclarationExts.kt`); spec re-pinned to "supertype"; interface cases added:
  unread `@Subscribe`, direct, superinterface, via a superclass, implemented in
  a superclass (reported once), generic `Reactor<E>` accepted, suppressed.
- [x] Rebuilt against the `.884` republished at 20:54 with the final texts:
  69 routing and 4 `routing-tests` tests green; full `build dokkaGenerate`
  green; dependency reports unchanged.
- [x] Interface change committed (`cb807268a4`).
- [x] Pre-PR run (FAIL: core-jvm `.884` unpublished). Review fixes applied:
  annotations used via a type alias are resolved (`isOf`); `@Suppress` on
  a supertype's function is honoured, and such a function still hides what it
  overrides; named arguments; KDoc wording. 5 cases added; 74 routing tests and
  full `build dokkaGenerate` green.
- [x] Review fixes committed (`11be7fcb93`).
- [x] Adapted to the final `HandlerKind` (`.884` republished 23:25):
  `HandlerKind.all`, `KClass` members, extension texts, noun constants.
  Parity cases for package-private Java receptors, which the runtime now
  matches by the JVM rules. 76 routing tests and full `build dokkaGenerate` green.
- [x] Adaptation committed (`77ffcee657`).
- [x] `master` merged and `./config/pull` run (`28a5dedb53`..`e79d9490da`);
  rolled-back `local/` pins restored; `.claude/settings.json` kept as it was.
- [x] Each error also tells that the class would fail at runtime with
  `MisplacedReceptorError` (`ReceptorErrors.kt`), as the runtime now throws it.
- [x] Runtime-failure wording committed.
- [x] `master` merged again (`3999562ef7`); version re-bumped to `.126`
  (`b5baffe6ec`), as `master` reached `.125`.
- [x] Adapted to core-jvm `.885` (republished 15:11 from `3563a586cb7`):
  `HandlerKind` replaced by `@Receptors` on the base classes; `HandlerKinds`
  became `BaseClass`, which finds the nearest class declaring `@Receptors` and
  loads it by name; no "kind" in names; nouns "subscriber" and "assignee".
  Base bumped to `.474`, which `.885` calls (`CharSequences.camelCaseWords`,
  `withIndefiniteArticle`); with `.472` the texts threw `NoSuchMethodError`.
- [x] Adapted to `.885` republished at 16:40 from `e94dac5f722`:
  `handlerClassNoun()`, `MisplacedReceptorError.SUPPRESSION_ID`, `MethodNoun`.
  The runtime now calls `@JvmSynthetic` receptors, as the processor already
  assumed; cases added for an unread one and for a synthetic override.
- [x] Adaptation to `.885` committed, together with the Base `.474` and CoreJvm
  `.885` versions, so that each commit compiles.
- [x] `Compiler` bumped to `.092` (Maven Local only; compiler repo branch
  `claude/core-jvm-885`), built on CoreJvm `.885` and Base `.474`, as the owner
  chose. In a consumer project the KSP processor gets `spine-server` only via
  `core-jvm-plugins` → `compiler-api`; with `.091` that was `.882`, which has no
  `Receptors`. Now `.885` and `spine-base` `.474`. 609 tests green.
- [x] Terminology, as the owner chose: a base class *supports* the receptor
  annotations it lists in `@Receptors` (`BaseClass.supports()`, was `reads()`);
  the first rule reports *unsupported* receptors. core-jvm followed in `.890`
  (`unsupportedReceptor()`, SpineEventEngine/core-jvm#1782).
- [x] Measured on core-jvm (`.885`, A/B with the processor excluded): about
  +0.12 s (5%) on `:server:kspKotlin`, nothing measurable on `:server:kspTestKotlin`,
  about 0.6% of compiling the server main code. Most of the cost is resolving
  all supertypes of each new concrete class (`hasResolvedSupertypes`); the
  annotation index that JFR shows is shared with the other processors.
- [x] False positive found in core-jvm (`WidenedPackageReactorProcess`): a class of
  another package overrides a package-private receptor through a `public` override
  in the package of the method. `Resolver.overrides()` tells only direct overrides,
  so `InheritedReceptors` follows the chain of overrides, as Java does.
- [x] Crash found in core-jvm, which forces its own `spine-server` (`.882`, without
  `Receptors`) for all configurations, KSP ones included: `NoClassDefFoundError`.
  The provider now creates `DisabledReceptorCheck` when `Receptors` cannot be loaded;
  it warns once per task if the compiled code sees `Receptors`, and is silent otherwise.
- [x] Both checked on a scratch copy of core-jvm with the republished `.126`:
  `:server:kspTestKotlin` passes with no suppression on `WidenedPackageReactorProcess`;
  with `.882` forced, no crash, `:core:kspKotlin` silent, each server KSP task warns.
- [x] Moved to Compiler `.093` (SpineEventEngine/compiler#112), built on CoreJvm
  `.890`; Base stays `.474`.
- [x] Pre-PR review fixes: named arguments, the binary name of a nested base class,
  `DisabledReceptorCheck` kept off the helpers that refer to server types, wording.
- [x] Draft PR SpineEventEngine/core-jvm-compiler#147 opened.
- [x] Review nits settled one by one with the owner: the error wrappers take
  the declarations, `noun` checks the origin, a test for a nested base class,
  KDoc wording, `Base.versionForBuildScript` at `.474`.
- [x] core-jvm `.890` and Compiler `.093` published; the published classes match
  the ones built against from Maven Local.
- [ ] Mark the PR ready once CI passes; re-run `/pre-pr` first.

## Log

- 2026-12-04 — drafted, approved, executing
- 2026-12-04 — `@Subscribe` check and `RouteProcessor` migration committed
- 2026-12-04 — scope widened by the owner to all handler kinds via `HandlerKind`;
  plan approved; waiting for core-jvm to publish `HandlerKind`
- 2026-12-04 — processor and spec written against the agreed `HandlerKind`
  signatures and texts; compiling waits for the Maven Local version
- 2026-12-04 — built against `.884`; full `build dokkaGenerate` green;
  review fixes applied; 62 routing tests green
- 2026-12-04 — core-jvm decisions mirrored: interfaces checked, "supertype"
  wording, new advice; built against the republished `.884`, all green
- 2026-12-04 — review fixes committed; adapted to the redesigned `HandlerKind`
- 2026-12-04 — `master` merged, `config` pulled; errors tell of the runtime failure
- 2026-12-07 — `master` merged, version `.126`; adapted to `@Receptors` in core-jvm `.885`
- 2026-12-07 — Compiler `.092`; "supports" terminology; measured and fixed on core-jvm;
  moved to Compiler `.093` and core-jvm `.890`
- 2026-12-08 — pre-PR review fixes applied; draft PR opened
- 2026-12-08 — review nits applied; dependencies published
