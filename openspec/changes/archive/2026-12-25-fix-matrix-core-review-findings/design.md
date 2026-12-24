# Design

## Context

See [proposal.md](proposal.md) for motivation. `ErrorHandler` parses both numeric seconds and HTTP dates, while server-provided `retry_after_ms` bypasses the header parser. `JsonCodec` has default `TypeRef` overloads that reject parameterized types but preserve compatibility for older providers; core already calls these overloads in third-party management operations. The accepted asynchronous architecture in `docs/architecture/sync-async-endpoints.md` calls for a shared approach and managed sync rather than method-by-method futures.

## Goals / Non-Goals

**Goals:**
- Make retry-delay handling safe for all valid input magnitudes and test both header parsing and response-provided delays.
- Preserve generic type tokens while ensuring provider incompatibility is clearly discoverable or surfaced at a deliberate boundary.
- Keep class-based decoding and existing provider implementations usable.
- Turn the asynchronous coverage finding into architecture work before expanding public async API surface.

**Non-Goals:**
- Implement the managed synchronization loop or broad asynchronous management API in this change; capture the design and sequence required before implementation/public API freeze.
- Add automatic retries or alter retry policy beyond safe delay representation.
- Remove the generic codec default or introduce an unsafe raw-type fallback.

## Decisions

1. **Saturate rather than wrap numeric header delays; reject invalid negative Matrix delays.** Parse arbitrarily long digit-only `Retry-After` values without letting `Long.parseLong` overflow, and use checked/saturating conversion for seconds-to-milliseconds. For the Matrix `retry_after_ms` field, reject negative values instead of clamping them, by throwing `CodecMatrixException` (`SDK_BAD_RESPONSE`) so that the failure stays within the `MatrixException` hierarchy, as [the exception design](../../../docs/architecture/exceptions.md) requires for an unusable error body. This preserves the server-requested waiting intent for valid large headers and prevents a malformed negative Matrix delay from being exposed as a retry interval.
2. **Do not erase generic types or add SPI surface by default.** Retain the complete `TypeRef` and current explicit unsupported-operation failure for providers that do not implement parameterized decoding. Document and test this provider requirement at generic core call sites and in the codec TCK. Only propose a capability API if compatibility checks against existing providers and the actual call sites demonstrate that documentation and explicit failure are insufficient; never fall back to raw `Class` decoding.
3. **Keep async work as deferred architecture follow-up.** The change records that broader asynchronous API and managed `/sync` behavior are not implemented; it does not implement them or imply design decisions have been accepted. The architecture document should clarify the outstanding design work before any public async API expansion.
4. **Keep the comment translation behavior-neutral.** Replace only the three French comments in `ErrorHandler` with concise English equivalents.

## Risks / Trade-offs

- [A saturated delay can be impractically long] → It is safer than retrying earlier than the server requested; callers retain the established delay value and may choose their own higher-level timeout policy.
- [Provider capability additions can affect third-party implementations] → Prefer a compatibility-preserving default and test the legacy class-only provider path; assess binary compatibility before choosing a public SPI shape.
- [Async design work may be mistaken for shipped functionality] → Update architecture documentation to label the managed loop and broad async API as planned, not implemented.

## Migration Plan

No migration is needed for consumers from delay parsing/comment changes. For codec providers, retain existing class-decoding usage; parameterized operations must report unsupported decoding clearly. Add no capability API unless compatibility checks demonstrate it is necessary. The asynchronous API work remains deferred until its design is completed and accepted.
