# Code Smells

Heuristics, not hard violations. Phrase each as `"possible <smell>"`, cite `File.java:line`, and suggest one concrete fix. Report only what is visible in the diff and its direct context; skip anything Spotless, Error Prone, or NullAway already enforces.

When extracting classes or methods in `<backend-repo>`, respect `AGENTS.md`: name orchestrators after their action (e.g., `SubjectCreator`), never create `*Helper`, `*Utils`, `*Manager`, or `*Processor` classes, and keep `Dto` reserved for `<base-package>.openapi.dto`.

| Smell | Signal in a Diff | Fix |
| --- | --- | --- |
| **Mysterious Name** | `get(String s)`, `check(str)`, `doStuff(id)` | Rename to reveal intent (`findActiveSubjectsByRole`) |
| **Long Method** | Method over ~40 lines or deep nesting | Extract cohesive private methods or use early returns |
| **Duplicated Code** | Same validation/mapping/query predicate in 2+ places | Extract one shared method or domain validator |
| **Magic Number** | `86400`, unexplained status codes or limits | Extract named constant or enum |
| **Feature Envy** | Method mostly calls getters of another domain object | Move behavior onto the owning domain type |
| **Shotgun Surgery** | One small change touches many unrelated contexts | Consolidate behind a single bounded-context facade/handler |
| **Primitive Obsession** | Raw `String`/`Long` IDs passed with repeated checks | Introduce a domain value object / Java `record` |
| **Long Parameter List** | `5+` parameters on a method or handler | Group into a parameter `record` |
| **Data Clumps** | Same 3+ fields travel together across signatures | Extract an immutable `record` |
| **Speculative Generality** | Interface/factory with 1 implementation and no second use (YAGNI) | Inline until a second concrete implementation exists |
| **Message Chains** | `a.getB().getC().getD()` | Hide delegate or ask the owning aggregate/facade |
| **Dead Code** | Unused private methods, commented-out blocks, obsolete flags | Delete (git history preserves it) |
