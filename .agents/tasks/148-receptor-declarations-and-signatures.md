---
slug: 148-receptor-declarations-and-signatures
branch: claude/angry-hofstadter-945a6d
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
    `duplicateReceptors`, `filterClash`, `filteredReceptor`.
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
- [ ] Phase 2 (next PR): signature rules (parameters, results, ignored results,
      throwables, access modifiers) from `ReceptorRules`, with `signatureMismatch` texts.
- [ ] Phase 3 (next PR): argument filters, clashing filters, duplicate receptors.
- [ ] Build once; open a new PR from `claude/angry-hofstadter-945a6d` (PR #149 was closed).

## Log

- 2026-12-09 — drafted on top of the commits of PR #149; that PR was closed, so the work goes up as a new PR.
- 2026-12-09 — phase 1 implemented; `:routing:build` passes against CoreJvm `.942` from
  Maven Local (106 tests). Known gaps, left to the runtime: static receptors of library
  superclasses, receptor annotations on accessors of interface properties, and deprecated
  results of interface functions.
