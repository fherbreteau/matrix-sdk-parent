---
description: Write the user documentation of a module or package
argument-hint: <module or package, e.g. matrix-core sync>
---

Based on `ai-review.md`:

Write the user documentation of: $ARGUMENTS

Read the actual code first: the documentation describes the API as it exists, not as it is planned. If a feature is missing or incomplete, say so in the limitations.

Include:

- overview
- architecture (place of the component among the modules, related SPIs)
- usage examples (compilable, with imports, without any application framework)
- limitations
- best practices (thread safety, `MatrixException` error handling, rate limiting, choice of codec / transport)

Write the result in Markdown, in English, in `matrix-docs/src/main/docs/<topic>.md` (create the folder if needed).
