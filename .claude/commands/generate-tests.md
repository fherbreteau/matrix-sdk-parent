---
description: Generate the JUnit 5 tests of a component
argument-hint: <component, e.g. Synchronizer>
---

Based on `ai-review.md`:

Generate the JUnit 5 tests of this component: $ARGUMENTS

Before writing:

- Read the component, its contracts and the existing tests of the module (`src/test/java`).
- Reuse the existing test doubles (`JsonCodecTester`, `TransportTester`) rather than creating new ones. Mockito is not declared in the build yet: only use it if you add it with `test` scope and say so.
- Use AssertJ for assertions.
- For JSON payloads, reuse the official examples from the Matrix specification (and cite their source in a comment): they also serve as regression tests.

Expected cases (adapt them to the component, and explain the ones that do not apply):

- nominal
- timeout
- invalid response (malformed JSON, missing required field)
- HTTP 401 error (`M_UNKNOWN_TOKEN`, `M_MISSING_TOKEN`)
- HTTP 429 error (`M_LIMIT_EXCEEDED`, honoring `retry_after_ms` / `Retry-After`)
- reconnection
- concurrent access, if the component is shared between threads

Constraints:

- One test = one behavior, named after that behavior.
- No real network call in unit tests.
- Tests in `matrix-core` do not depend on any concrete JSON library.
- Test names, `@DisplayName` values, comments and assertion messages are in English.

Then run `./mvnw -pl <module> -am test` and report the actual result (success, or failures with the output).
