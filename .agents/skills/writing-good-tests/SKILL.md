---
name: writing-good-tests
description: Principles and patterns for writing high-signal Java 21, JUnit 6 (Jupiter), AssertJ, and Mockito tests in <backend-repo>. Use when writing or reviewing unit, slice, or integration tests, adding mocks (@Mock / @MockitoBean), or fixing bugs with the Prove-It Pattern. Complements spring-boot-testing (slices & tools) and validation (running tests).
---

# Writing Good Tests

> Adapted for `<backend-repo>` (Java 21, Spring Boot 4.2, JUnit 6, AssertJ, Mockito, H2 / Oracle 21c) from `obra/superpowers` (`writing-good-tests.md`) and `addyosmani/agent-skills` (`test-driven-development`).

## Overview

A test exists to catch a specific break. Two principles govern everything here:

```
1. Every test names the break it catches
2. Every test exercises the real thing
```

For bug fixes, follow the **Prove-It Pattern**: reproduce the bug with a failing test first, run it via `task test:selected` (see `validation`), confirm it fails for the right reason, then fix the production code.

## Principle 1: Name the Break

Before writing the test body, answer: **what production change should make this test fail — and is that change a bug or a decision?** A test earns its place by catching a wrong branch, missing side effect, wrong argument, boundary case, or broken contract.

**Derive expectations independently.** Use literals and hand-checked fixtures; `@ParameterizedTest` with `@CsvSource` / `@MethodSource` and literal expected values is preferred for boundary/rule tables. Never compute the expected value using the production helper under test:

```java
// BAD: Mirror assertion — the same production helper computes both sides
var expected = CodeFormatter.normalize("  ab-12  ");
assertThat(service.formatCode("  ab-12  ")).isEqualTo(expected);

// GOOD: Hand-derived literal expectation
assertThat(service.formatCode("  ab-12  ")).isEqualTo("AB-12");
```

**No change detectors.** If only intentional decisions can fail a test (a constant's value, exact log wording, private helper structure), it fires on refactoring and sleeps through real bugs. Test the behavior that depends on the decision (e.g., *"a failing call is retried 3 times and the 4th attempt never happens"*, not `assertThat(MAX_RETRIES).isEqualTo(3)`).

**Your code, not the framework.** Test the contract your code makes at its boundaries — validation rules, domain invariants, authorization checks, query predicates, HTTP status/payloads. Spring MVC routing, Jackson wiring, and JPA `save()` internals are the framework's tests, not yours. Inside your code, trivial getters, constructors, and pass-through delegations earn tests only when they validate, normalize, default, or enforce invariants.

### Gate Function

```
BEFORE writing the test body:
  Name the production change that would make this test fail.

  Cannot name one            -> redesign around an observable behavior
  Only intentional decisions -> change detector; test the behavior that depends on it

  Confirm the expected value is derived without the code under test.
  IF it reuses the code's logic or helpers:
    Replace it with a literal or hand-checked fixture
```

## Principle 2: Exercise the Real Thing

**The mock earns no assertions.** A mock verification only proves the mock was called, not that the collaborator or system works. Assert the observable result or state change; use `verify(...)` only when the side effect itself (e.g., publishing an event, invoking an external port) is the contract.

**Mock at the right level.**
- Pure domain logic & aggregates: no Spring context, no mocks (or minimal port stubs).
- Application handlers: `@ExtendWith(MockitoExtension.class)` with `@Mock` only for external ports/repositories; keep mappers or value objects real when fast.
- Web / JPA slices: use `@WebMvcTest` (`MockMvcTester` + `@MockitoBean`) or `@DataJpaTest` (H2) per `spring-boot-testing` — never mock `EntityManager` or repositories in a `@DataJpaTest`.
- Real Oracle SQL, Liquibase schema, security filter chain, and transaction boundaries: verify against the running app via the `run` skill.

**Make doubles specific.** Avoid `any()` when the argument value is part of the contract. Give each branch (success, not found, unauthorized `AccessDeniedException`, invalid input) its own focused test.

```java
// BAD: Overly permissive stub hides wrong-ID bugs
when(repository.findById(any())).thenReturn(Optional.of(entity));

// GOOD: Exact ID contract verified
when(repository.findById(SUBJECT_ID)).thenReturn(Optional.of(entity));
```

## Principle 3: Keep Tests Readable and Isolated

- **Arrange-Act-Assert** with clear visual separation and AssertJ fluent assertions (`assertThat(...)`, `assertThatThrownBy(...)`).
- **One behavior per test** (multiple `assertThat` assertions on the same outcome or `assertSoftly` are fine; avoid testing unrelated workflows in one method).
- **No production test-only hooks.** Never add package-private setters, `@VisibleForTesting` bypasses, or `if (testMode)` branches just to appease a test.
- **No shared mutable state.** Never rely on test execution order or shared static entities across test methods.

## Stack Verification

Use the `validation` skill (`task test:selected MODULE=... TESTS=...`) to run focused tests during Red-Green-Refactor, and `run` when real-profile verification is required by `AGENTS.md`.
