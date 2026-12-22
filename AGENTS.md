# AGENTS.md — KeepKeys

## Stack & Architecture
- **Stack:** Android Java 8 (`minSdkVersion 23`, `targetSdkVersion 30`), Gradle, JUnit 4.
- **Base Package:** `com.security.keepkeys`
- **Hexagonal Layers:**
  - `domain/`: Pure Java (`CredentialEntry`, `KeyVaultException`, `CredentialRepositoryPort`). Zero Android imports.
  - `application/`: Use cases (`ManageCredentialsUseCase`, `CredentialVaultService`).
  - `infrastructure/`: Adapters (`XmlCredentialRepositoryAdapter`, `InMemoryCredentialRepositoryAdapter`).
  - `datosLocal/AccesoXML.java`: Deprecated legacy facade delegating to the hexagonal service.

## Applicable Skills (`.agents/skills/`)
- `code-quality`: Java correctness, exception handling, `try-with-resources`, avoiding smells.
- `code-simplification`: Preserve hexagonal boundaries and simplify without changing behavior.
- `systematic-debugging`: Root-cause tracing before patching.
- `writing-good-tests`: High-signal JUnit 4 tests (*Prove-It* pattern, literal expectations).
- `backend-pr-review`: Pre-PR hygiene, hexagonal boundary check, security review.

## Verification & Git Rules
- Build & tests: `./gradlew test` (requires JDK + Android SDK installed).
- **Git rule:** Never push directly to `master`. Work on feature branches and merge via Pull Request.
