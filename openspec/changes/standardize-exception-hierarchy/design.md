# Design

## Context

See [proposal.md](proposal.md) for motivation. `docs/architecture/exceptions.md` defines the hierarchy and error-code policy. `HttpTransport` returns responses and reports communication failures; `matrix-core` maps error responses; `JsonCodec` reports blocking parse/serialization errors. The planned changes intentionally break source/binary compatibility before the first release.

## Goals / Non-Goals

**Goals:**
- Implement the accepted common base, response-only HTTP status branch, transport/codec exception semantics, and naming convention.
- Route all relevant core response handling through a single predictable mapping path.
- Document the intentional public API break and validate it with tests/Javadocs.

**Non-Goals:**
- Add an exception for features unsupported by server specification versions; those requests are sent and server errors surfaced.
- Change room-version refusal semantics beyond the separate room-version feature design.
- Catch non-blocking or recoverable compatibility cases that the architecture says should be logged.

## Decisions

1. **Keep code/message on `MatrixException`; move HTTP status to `ResponseMatrixException`.** This prevents local/transport/codec failures from pretending to have a server status while preserving status for actual responses.
2. **Use named SDK codes only when no Matrix code fits.** Preserve response Matrix codes for server errors and use the established `SDK_` codes for transport, codec parse, unsupported server, and room-upgrade errors.
3. **Centralize response decoding in core.** Transports return all HTTP statuses; core decodes `ErrorBody` and chooses the response subtype. Login and UIA handling must not return `null` for errors when the accepted contract requires an exception.
4. **Rename the UIA class despite compatibility break.** Apply the `*MatrixException` naming rule uniformly and update imports/Javadocs/tests; do not retain an alias unless a compatibility decision explicitly reverses the accepted pre-release break.
5. **Keep codec errors privacy-safe.** Preserve the root cause, but never put full request/response body text into exception messages.

## Risks / Trade-offs

- [Removing inherited HTTP status and renaming a public exception breaks consumers] → The project is pre-release; call out the break and verify all references compile after migration.
- [Response decoding itself can fail] → Surface a codec failure with the original cause rather than masking it as a response exception.
- [HTTP errors without a Matrix body may lack a Matrix code] → Preserve nullable/SDK fallback semantics according to `MatrixException`'s documented contract.

## Migration Plan

Before the first release, rename the UIA exception and update code using base-class HTTP status access to use `ResponseMatrixException` where applicable. Verify source references with repository search, run all module/TCK tests, and provide migration notes for downstream pre-release users.
