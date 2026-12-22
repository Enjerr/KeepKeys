---
name: backend-pr-review
description: Pre-PR adversarial self-review gate for <backend-repo> branches before opening or updating a GitHub Pull Request. Audits git diff against main for edge cases, Oracle/JPA pitfalls, HikariCP transaction boundaries, hexagonal/ArchUnit guardrails, fail-closed authorization, test realism, and Backend PR description completeness (Mermaid diagram + Infrastructure impact). Trigger on "revisa esta PR", "antes de abrir la PR", "pre-PR check", "backend-pr-review", or "audita mi rama".
---

# Backend Pre-PR Adversarial Review Gate

Run this review on `git diff main...HEAD` (plus uncommitted changes) **before** pushing or requesting human review. Report findings ordered by severity (**Blocker (High) / Recommended (Middle) / Minor (Low)**) before editing code unless the user asked to fix automatically.

When reviewing an existing GitHub Pull Request:
- Post **all High (`Blocker`) and Middle (`Recommended`)** findings as inline review comments on each corresponding class/file in the PR.
- If there are **no High or Middle** findings, explicitly summarize what was reviewed and verified before indicating or submitting `approve`.

## 1. Scope & Git Hygiene

1. Run `git status --short` and `git diff --stat main...HEAD`.
2. Flag any untracked or unrelated files (e.g. local agent config, `.env`, scratch logs, unrelated WIP) that must **not** be staged into the PR.
3. Verify PR title convention: Conventional Commits; if `openapi/swagger/` changed, the squash PR title **must** start with `feat`, `fix`, `perf`, or `revert` (required by `release-please` and `contract-validation`).

## 2. Edge Cases, Queries & Oracle Parity

Audit every changed query, batch processor, mapper, and service:
- **Input & cache normalization parity:** if an in-memory cache sits in front of a case-insensitive lookup (`upper(...)` / `IgnoreCase`), verify the cache key uses the exact same canonicalization (`trim()` + `toUpperCase(Locale.ROOT)`) and that blank/empty inputs short-circuit before hitting repositories or facades.
- **Logical deletes (`IS_DELETED`):** check whether queried entities (`Subject`, `SubjectProfile`, etc.) carry a `deleted` / `IS_DELETED` column and filter `deleted = false` where live records are required.
- **Multi-row safety (`NonUniqueResultException`):** verify `Optional<T>` queries cannot throw `NonUniqueResultException` under case-insensitive or non-unique predicates (prefer `Pageable` `PageRequest.of(0, 1)` + deterministic `order by` when appropriate).
- **Oracle index awareness:** note when functions like `upper(col)` bypass a non-functional Oracle index (e.g. `UK_*`) and evaluate whether table volume + caching makes it acceptable or requires a functional index in `<infra-repo>`.
- **Oracle `VARCHAR2` semantics (`BYTE` vs `CHAR`):** when a PR introduces or starts writing to a bounded string column, verify in `<infra-repo>` Liquibase changelogs that both the main table and its `_AUD` audit mirror declare `VARCHAR2(N CHAR)` (not `BYTE`), otherwise `AL32UTF8` multibyte characters (`á`, emojis) pass Java validation and fail at runtime with `ORA-12899`.
- **Unicode whitespace & code-point length parity:** flag `String.trim()` / `String.length()` / `@Size` on OpenAPI-bounded free-text fields where Unicode whitespace (`\u2003`) or supplementary code points (emojis) diverge from `isBlank()`, `strip()`, `codePointCount`, and `@CodePointSize` (`x-code-point-size: true`).
- **H2 test realism:** verify `@SicDataJpaTest` fixtures respect real Oracle `UNIQUE` and `NOT NULL` constraints (do not insert duplicate unique keys that only pass in H2), test multibyte string persistence when applicable, and assert explicit negative cases (wrong profile, inactive status, logically deleted).
- **Focused unit & HTTP tests:** one behavior per test method; cover `null` vs. ASCII blank vs. Unicode whitespace (`\u2003`) separately (never claim both in the test name if only one is tested), exact boundary lengths (`maxLength` accepted and `maxLength + 1` rejected, including supplementary code points over HTTP), optional collaborators, `NotFound` branches, and deadline/window expiration under pessimistic lock.
- **SonarQube hygiene (main & test):**
  - **Production (`src/main`):** never swallow exceptions in a `catch` block without logging the exception object or rethrowing (`java:S1166`, `java:S2486`); extract constants for string literals repeated 3+ times (`java:S1192`); keep cognitive complexity low (`java:S3776`); remove unused parameters, imports, or local variables (`java:S1172`, `java:S1128`, `java:S1481`); prefer `Objects.isNull`/`nonNull` in streams and lambdas.
  - **Tests (`src/test`):** flag 3+ identical tests that only vary an input value (`@ParameterizedTest`, `java:S5976`), `assertThat(x.length()).isEqualTo(n)` instead of `assertThat(x).hasSize(n)` (`java:S5838`), and multiple throwing invocations inside `assertThatThrownBy` lambdas (`java:S5778`).
- **OpenAPI & Bruno parity:** verify operation descriptions list all real functional `4xx` statuses/error codes (`400`, `403`, `404`, `409`), confirm `npm run bundle:all` was re-run after the last `openapi/swagger/` edit, and check generated `.bru` examples (e.g. `409`) do not carry stale `400` payloads from other contexts.

## 3. Architecture, Security & HikariCP Guardrails

Cross-check against `AGENTS.md` and `.github/agents/architecture-reviewer.agent.md`:
- **Hexagonal & Modulith boundaries:** no cross-context imports outside `<provider>.api` (except `masterdata::domain` and shared `Documents`); no `<base-package>.openapi.dto.*` outside `infrastructure.web`; no hand-written `*Dto` classes.
- **Mapping & nullability:** every new/touched `@Mapper` enforces `unmappedTargetPolicy = ReportingPolicy.ERROR` (or `@MapperConfig`); every new production package has `@NullMarked` `package-info.java`; constructor injection only (no `@Autowired` fields).
- **Authorization (fail-closed):** coarse `@PreAuthorize` on controllers + ownership/active-subject enforcement in application use cases; preserve `AccessDeniedException` (403); no broad `catch (Exception/Throwable)`.
- **Transaction boundaries (HikariCP pool safety) & lock-time TOCTOU:** no external HTTP calls, heavy horizontal services (document rendering, file upload/download, Geiser, Portafirmas, Mail, Cl@ve), or CPU/I/O-intensive work inside `@Transactional` or `@ApplicationModuleListener` (unless paired with `Propagation.NOT_SUPPORTED` / `NEVER`). Split with `TransactionTemplate` (short read-only TX -> outside-TX work -> short write TX). When acquiring a pessimistic lock (`findByIdForUpdate`), verify that state, ownership, **and** time-sensitive invariants (deadlines/windows against current `Clock` and the locked entity) are re-validated under the lock using pre-resolved values (without external/masterdata calls inside the TX).
- **Dead code & duplicate invariants:** remove unused methods or document explicitly with Javadoc why a facade contract method is intentionally retained; do not duplicate domain invariants, constants, or identical `DomainError` subclasses across `application` and `domain` layers.

## 4. Verification Gates

Before declaring the branch PR-ready, verify:
1. **Spotless:** `./mvnw spotless:check` (or `spotless:apply` on touched files).
2. **Focused tests + ArchUnit guardrails:** run affected unit/persistence tests plus `WebContractBoundaryGuardrailTest`, `MapStructPolicyGuardrailTest`, `TransactionBoundaryGuardrailTest`, and existing `<base-package>.core.architecture.*GuardrailTest`.
3. **SonarQube Quality Gate:** run `task sonar:check` when VPN + `SONAR_TOKEN` (`mise.local.toml`) are available, or explicitly audit `git diff` against the SonarQube hygiene rules in Section 2 (`new_violations = 0`).
4. **Local runtime check:** confirm whether behavioral/JPA/security/HTTP changes were exercised against a running instance (`/api/v1/...` via `.agents/skills/run/SKILL.md`), or state explicitly why runtime verification was skipped or blocked (e.g. missing `DEV` backfill data).

## 5. PR Description & Handoff Output

Produce a ready-to-paste PR description checklist containing:
- Concise summary of what changed and why (linked to `<TICKET-*>`) — never leave `Summary` empty.
- **Contract impact:** verify **exactly one** checkbox is marked (never both).
- **Mermaid diagram** (`flowchart TD` / `sequenceDiagram`) whenever the PR introduces or alters a processing, batch, event, or multi-step flow.
- Exact tests and runtime checks executed.
- **`## Infrastructure impact`** section (`Infrastructure impact: none` or exact `<org>/<infra-repo>` Liquibase changesets, config placeholders, data backfills, and rollout order for `dev`/`pre`) — never leave placeholders unfilled.
