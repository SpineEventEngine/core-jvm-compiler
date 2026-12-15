---
slug: 148-receptor-declarations-and-signatures
branch: claude/receptor-filter-duplicate-checks
owner: claude
status: in-review
started: 2026-12-09
---

## Goal

The KSP check in `routing` (`ReceptorPlacementProcessor`) reports at compile time every
receptor that the runtime of CoreJvm rejects, with the same wording as the runtime
(issue #148):

1. Receptor annotations on wrong kinds of declarations: static methods (Java `static`,
   Kotlin `@JvmStatic`, including functions of companion objects) and Kotlin property
   accessors (`@get:`/`@set:` use-site targets).
2. Receptors returning the deprecated `io.spine.server.model.Nothing` or
   `io.spine.server.model.DoNothing`, alone or as a type argument.
3. Receptors with wrong signatures: parameters, return types, and thrown exceptions as
   errors; access modifiers as warnings.
4. The other model errors of a single class: argument filters on receptors that
   cannot have them, clashing filters, duplicate receptors.

## Context

- Issue: SpineEventEngine/core-jvm-compiler#148.
- This branch starts with the commits of the closed PR #149, which adopt the renames of core-jvm#1788
  (`MisplacedReceptorAnnotationError`, `unsupportedReceptorAnnotation()`, …) and keeps
  the former suppression ID `"MisplacedReceptor"`.
- CoreJvm, since `2.0.0-SNAPSHOT.942`, provides in `io.spine.server.model`:
  - `receptorAnnotationOnStatic()`, `receptorAnnotationOnAccessor()`, `PropertyAccessor`;
  - `deprecatedResult()`, `DeprecatedResultError.replacements`;
  - `ReceptorRules` (`ASSIGN`, `COMMAND_SUBSTITUTE`, `COMMAND_REACTION`, `REACT`,
    `SUBSCRIBE`, `ignoredResults`, `of()`), `ParamsRule`/`ParamRule`/`TypeMatch`,
    `ResultRule`/`ResultShape`;
  - `SignatureTexts.kt`: `returnTypeMismatch`, `parametersMismatch`,
    `accessModifierMismatch`, `prohibitedException`, `signatureMismatch`,
    `filterClash`, a text per case of duplicate receptors (`duplicateCommandReceptors`,
    `duplicateEventReceptors`, `duplicateFilterValues`, `duplicateStateSubscribers`,
    `duplicateRejectionReceptors`, `duplicateRejectionCommandReceptors`), and
    `filteredCommandReceptor`, `filteredStateSubscriber`.
- CoreJvm `2.0.0-SNAPSHOT.951` (core-jvm#1793, core-jvm#1794) rejects methods with several
  receptor annotations and provides `severalReceptorAnnotations()`.
- The runtime order of checks per method (`checkReceptorPlacement`): several receptor
  annotations, unsupported annotation, static, accessor, inherited. Only the first problem
  of a method is reported.
- Compiler `2.0.0-SNAPSHOT.101` (compiler#114) is built with CoreJvm `.951`.

## Plan

- [x] Adopt the renames (PR #149, done by the earlier session).
- [x] Move `CoreJvm.version` to `2.0.0-SNAPSHOT.942`.
- [x] Phase 1 (this PR): kinds of declarations and deprecated results.
  - [x] Static receptors: Java `static` methods, `@JvmStatic` functions of handler
        classes, companion objects, and objects; reported against the handler class.
  - [x] Property accessors with receptor annotations, at the accessor.
  - [x] Deprecated results by walking the resolved return type.
  - [x] Suppression: static and accessor cases honour the misplaced-annotation IDs;
        deprecated results are not suppressible, as at runtime.
  - [x] Several receptor annotations of a method, checked before the other rules.
  - [x] Specs in `ReceptorDeclarationSpec`, Java and Kotlin.
- [x] Phase 2 (PR stacked on #150): signatures, from `ReceptorRules`.
  - [x] Check each correctly placed receptor of a concrete class. The runtime scans only
        the methods declared in the class whose model it builds, so the receptors of abstract
        classes, such as `handle(C)` of `SingleCommandAssignee<C>`, are not checked.
  - [x] A deprecated result goes first and hides the signature problems, as at runtime.
  - [x] Compare the types after erasure: the first bound of a type variable, the expanded
        type alias, an extension receiver as the first parameter, an array for `vararg`.
  - [x] Parameters: `ParamsRule` with `IMPLEMENTING` (a class, not an interface) and
        `EXACTLY`. The `(entity)` option is not visible to KSP; `EntityState` stands for it.
  - [x] Results: the algorithm of `ReturnTypes` and `TypeMatcher`: the raw class has the
        shape, and each own type parameter, with `Optional` unpacked, is of the type.
        A class with no own type parameters matches any element type, so `@React` rejects it
        because of the prohibited rejections.
  - [x] Exceptions: `Resolver.getJvmCheckedException()` for `throws` and `@Throws`.
  - [x] Access modifiers: warnings, with no sentence about the runtime failure unless
        there are errors too, since the runtime only logs them.
  - [x] No suppression: the runtime has none for signatures.
  - [x] Defer a receptor until the types of its signature are resolved.
  - [x] `ReceptorSignatureSpec`, comparing the errors with the ones of the runtime.
  - [x] Fix the fixtures of the other specs which the new rules reject.
- [x] Phase 3 (next PR): argument filters, clashing filters, duplicate receptors.
  - [x] CoreJvm `2.0.0-SNAPSHOT.990` (core-jvm#1807): a text per case of duplicate
        receptors, listing all of them, and of `@Where` on a command receptor or a state
        subscriber; suppression IDs `DuplicateReceptor` and `ReceptorFilterClash`.
  - [x] `ReceptorScan` collects the receptors that pass the signature check, per class and
        kind of receptors (`ReceptorRules`), and reports filters, duplicates, and clashes.
  - [x] `ReceptorScanSpec`, comparing the errors with the ones of the runtime.
- [x] Build once; open a PR from `claude/receptor-filter-duplicate-checks`.
- [x] Follow-up (#153, branch `claude/receptors-of-supertypes-b1ce48`): accessors and static
      functions that a handler class gets from interfaces and library superclasses.

## Log

- 2026-12-09 — drafted on top of the commits of PR #149; that PR was closed, so the work goes up as a new PR.
- 2026-12-09 — phase 1 implemented; `:routing:build` passes against CoreJvm `.942` from
  Maven Local (106 tests). Known gaps, left to the runtime: static receptors of library
  superclasses, receptor annotations on accessors of interface properties, and deprecated
  results of interface functions.
- 2026-12-10 — phase 2 implemented in `SignatureCheck`, `RuleMatcher`, `JvmSignature`, and
  `JvmTypes`. `ReceptorSignatureSpec` passes each class to the runtime model too, so the spec
  fails if the compile-time rules or texts differ from the ones of CoreJvm. Known gaps, left to
  the runtime: a `protected` receptor overriding a method without `@ContractFor`, and the
  `(entity)` option of a state whose class implements `EntityState` without it.
  Other known gaps, found by reading the code: a result declared as `kotlin.Unit` in Java or
  as a type variable bound by `Unit` passes as `void`, and `@Throws` under an import alias is
  missed. A Kotlin value class is not unwrapped, so a receptor taking a value class over
  a signal is reported, though the runtime would accept it.
- 2026-12-10 — gaps closed: a Java result of `kotlin.Unit` and a type variable bound by `Unit`
  are not `void`; `@Throws` under an import alias is read. Decided: a value class taken or
  returned by a receptor is rejected on purpose, before the runtime rules, with its own error;
  it hides the contract of the receptor. The `(entity)` option stays with the runtime: it is
  kept only in the descriptor, and other options set in `Entities.option_list` generate the
  same code. A `protected` receptor whose contract method is not marked with
  `@ContractFor`, or requires another annotation, is reported with the texts of CoreJvm
  (`SignatureTexts`), with the methods referenced as the runtime references them.
- 2026-12-10 — decided: receptors may not declare type parameters (core-jvm#1799). CoreJvm
  `2.0.0-SNAPSHOT.960` rejects them with the `typeParameters` text, first among the signature
  errors, and so does the check. Type parameters of the class do not count.
- 2026-12-10 — decided: receptors may not have parameters with default values
  (core-jvm#1801). The error follows the one about type parameters. A function annotated
  with `@JvmOverloads` is reported once, so its generated overloads are no longer checked
  one by one.
- 2026-12-14 — phase 3 implemented in `ReceptorScan`. The overloads of `@JvmOverloads` need
  no handling: default values are rejected since core-jvm#1801. Known gaps, left to the
  runtime: filter values equal only after parsing (`1` and `+1`), a subscriber of
  `EntityStateChanged` clashing with state subscribers, and receptors of a class checked in
  different rounds.
- 2026-12-15 — #153 implemented in `InheritedReceptors`, which closes the gaps of phase 1 with
  static receptors of library superclasses and accessors of interface properties. The check
  recognizes a library class by its origin, since KSP gives a containing file for a class of
  a Java library.
  Known gaps, left to the runtime: functions of library superclasses with an annotation that
  the base class does not support, and private accessors of library properties with a backing
  field, since KSP does not tell if such an accessor has a method.
- 2026-12-15 — decided: a receptor annotation on a property accessor is a misuse for any
  property, so it is an error where the property is declared, even if the runtime does not see
  it: for an accessor without a method, and for a class which is not a handler or an interface.
  The error refers to the documentation of the annotation and mentions no runtime failure.
  Accessors of library supertypes are still reported at the concrete handler class.
  It is the only problem reported for an accessor, once per annotation. The texts about several
  annotations, unsupported ones, and static methods suggest that the accessor could be
  a receptor without that problem.
