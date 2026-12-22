# Correctness Checklist (Java 21 & Spring Boot 4.2)

Focused correctness signals for code review and refactoring in `<backend-repo>`.

## Null Safety (JSpecify + NullAway)
- Chained calls on `@Nullable` values without guards.
- `Optional.get()` without `isPresent()`; prefer `orElseThrow(...)`.
- Returning `null` from a non-`@Nullable` method or returning `null` instead of an empty collection.
- Missing `package-info.java` with `@NullMarked` on new/modified production packages in `<base-package>.{core,shared}`.

## Exception Handling (Fail-Closed)
- Empty `catch` blocks or broad `catch (Exception | Throwable)` that swallow errors or return `null`/empty fallbacks.
- Lost stack traces (`throw new DomainException(e.getMessage())` without passing `e` as cause).
- Catching and replacing `AccessDeniedException` (must propagate to yield HTTP 403).
- Logging PII or secrets in exception messages.

```java
// BAD: Lost cause
catch (IOException e) {
    throw new StorageException(e.getMessage());
}

// GOOD: Preserves cause and boundary ID only
catch (IOException e) {
    throw new StorageException("Document upload failed for documentId=" + documentId, e);
}
```

## Resource Management
- Manual `close()` instead of `try`-with-resources (leaks on exception paths).

## Transactions & JPA (`hikari.maximum-pool-size: 10`)
- Multi-step writes without `@Transactional`, or query handlers mutating state instead of using `@Transactional(readOnly = true)`.
- **Self-invocation**: calling a `@Transactional` or `@Async` method via `this.*` bypasses the Spring proxy.
- **Long transactions**: running HTTP/SOAP, SMTP, DMS, DOCX/PDF rendering, or file streams inside `@Transactional` or default `@ApplicationModuleListener` (`REQUIRES_NEW`); split with `TransactionTemplate` or `Propagation.NOT_SUPPORTED` per `AGENTS.md`.
- **Optimistic locking & lazy loading**:
  - `try/catch (OptimisticLockingFailureException)` around `save()` inside `@Transactional` (the flush/commit exception occurs after the method returns).
  - Mapping lazy relations after the transaction closes with `open-in-view: false`.
  - Bulk `@Modifying` JPQL updates without `clearAutomatically = true` when the same persistence context continues reading.
