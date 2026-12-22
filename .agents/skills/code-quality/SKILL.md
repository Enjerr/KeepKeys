---
name: code-quality
description: Review and refactoring checklist for Java 21 / Spring Boot 4.2 code in <backend-repo> — code smells, correctness, performance signals, and Spring Boot 3-to-4 outdated APIs. Use when reviewing PRs, refactoring existing classes, or auditing diffs. Project rules in AGENTS.md and architecture-reviewer always take precedence.
---

# Code Quality Checklist (`<backend-repo>`)

> Adapted from `piomin/claude-ai-spring-boot` (`skills/code-quality`), filtered for `<backend-repo>` (Java 21, Spring Boot 4.2, Lombok fluent accessors allowed, Liquibase in `<infra-repo>`, JSpecify `@NullMarked`, Error Prone + NullAway).

## Precedence & Non-Goals

1. **The repo wins.** `AGENTS.md` and `architecture-reviewer` override any generic heuristic here. Specifically:
   - **Lombok is allowed** in `<backend-repo>` (fluent accessors, `@RequiredArgsConstructor`, etc.), except `@Data`/`@EqualsAndHashCode`/`@ToString` over JPA associations.
   - **Liquibase (`<infra-repo>`)** owns DDL (`ddl-auto: validate`), not Flyway.
   - **H2 + Oracle 21c** are used for persistence verification, not PostgreSQL Testcontainers.
2. **Skip what tools enforce.** Do not flag formatting, import order, or nullability/static issues already enforced by Spotless, Error Prone, and NullAway (`ERROR` mode).
3. **Every finding is citable.** Reference `File.java:line`, explain the concrete risk, and propose a minimal fix.

## Reference Guides

- [references/smells.md](references/smells.md) — 12 diff-level code smells (heuristics) and concrete Java refactorings
- [references/spring-boot-4-apis.md](references/spring-boot-4-apis.md) — Outdated Spring Boot 3 / Jackson 2 / Spring Security patterns to replace in Spring Boot 4.2
- [references/correctness.md](references/correctness.md) — Exception handling, resource management, transactions, and JPA correctness checks

## Quick Red-Flag Table

| Category | Red Flags |
| --- | --- |
| **Exceptions** | Empty `catch`, broad `catch (Exception \| Throwable)`, lost stack trace (`new RuntimeException(e.getMessage())`), silent `null`/empty fallback |
| **Resources** | Manual `close()` instead of `try`-with-resources |
| **Transactions** | Multi-step writes without `@Transactional`, `this.*` self-invocation bypassing proxy, HTTP/SOAP/SMTP/DMS/DOCX/PDF inside `@Transactional` |
| **JPA / Queries** | N+1 lazy access in loops, `findAll()` without pagination, unescaped `LIKE` from user input, `IDENTITY` instead of Oracle `SEQUENCE` |
| **Spring Boot 4** | `@MockBean`/`@SpyBean`, `com.fasterxml.jackson.databind.ObjectMapper`, blocking `WebClient`, `TestRestTemplate`, `@Autowired` field injection |
| **Code Smells** | Long methods (>40 lines), `5+` parameters, feature envy, primitive obsession, speculative abstractions |
