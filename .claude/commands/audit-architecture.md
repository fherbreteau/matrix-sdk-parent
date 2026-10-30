---
description: Audit of a public API or module
argument-hint: <interface, package or module>
---

Based on `ai-review.md`:

Analyze this public API: $ARGUMENTS

In particular, check that:

- `matrix-core` and `matrix-model` only import `java.base` / `java.net.http` / `java.logging`;
- models carry no serialization annotation;
- no type from an `internal` package or from a third-party library leaks into a public signature;
- every operation remains available in synchronous mode, and the asynchronous variant goes through `CompletableFuture` / `Flow` without duplicating the business contracts;
- extension points go through SPI rather than through inheritance of concrete classes;
- the public Javadoc is present and written in English.

Propose:

- **future compatibility risks**: what will be hard to evolve without breaking (non-final classes, exposed records, closed enums facing a growing spec, ambiguous overloads…)
- **possible simplifications**
- **dependency issues** (between modules, and towards the JDK)
- **SPI improvements**

For each proposal, give the location (`file:line`), the expected benefit and the migration cost for existing users. End with the three top-priority actions.

Write the audit in English.
