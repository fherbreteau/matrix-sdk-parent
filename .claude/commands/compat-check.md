---
description: Source, binary and serialization compatibility audit of a change
argument-hint: "[base git ref, default: latest tagged version]"
---

Based on `ai-review.md`:

Audit the compatibility of the changes against: $ARGUMENTS
(if no ref is given, compare to the latest tag, or failing that to the uncommitted state of the repository).

Limit the analysis to the public API: everything outside an `internal` package in `matrix-core` and `matrix-model`, plus the SPI contracts.

For each API change, answer the four questions:

1. Does this change break existing code? (source compatibility)
2. Does this change break serialization? (JSON shape produced/accepted, field names, default values, record components)
3. Does this change break binary compatibility? (signature, return type, abstract method added to an SPI interface, class made final/sealed…)
4. Could this change have been done through an extension?

Present the result as a table:

| Element | Source | Binary | Serialization | Extension possible? | Recommendation |
|---|---|---|---|---|---|

Then conclude with the required version bump (patch / minor / major) according to SemVer.

Write the audit in English.
