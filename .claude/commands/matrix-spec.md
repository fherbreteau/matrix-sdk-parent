---
description: Check the compliance of an endpoint, model or event with the Matrix specification
argument-hint: <endpoint, record or event type, e.g. /sync or m.room.member>
---

Based on `ai-review.md`:

Act as an expert of the Matrix specification (Client-Server API, https://spec.matrix.org/v1.19/client-server-api/).

If the website is not reachable, use the specification sources of the same version, when available locally in `specs/matrix-spec-1.19/` (git-ignored, from the `v1.19` tag of `matrix-org/matrix-spec`): OpenAPI definitions in `data/api/client-server/`, event schemas and examples in `data/event-schemas/`, text in `content/`. Always cite the versioned online URL, never the local path.

Subject: $ARGUMENTS

1. Find the matching elements in the code (records in `matrix-model`, methods in `matrix-core`).
2. Compare them with the current specification:
   - HTTP method, path and query parameters
   - required authentication and rate limiting
   - required / optional fields, types, default values
   - possible error codes (`errcode`) and HTTP statuses
   - behavior with unknown fields and future versions
3. Report the gaps, each with: location (`file:line`), what the spec says (link to the section and version), what the code does.
4. List the official JSON examples from the spec that are useful as regression test fixtures (the `example` entries of the OpenAPI definitions and the files of `data/event-schemas/examples/`).

If a point of the spec is ambiguous or changed between versions, say so explicitly rather than settling it.

Write the report in English.
