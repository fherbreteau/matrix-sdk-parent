# Design

## Context

See [proposal.md](proposal.md) for motivation. The reviewed JDK provider currently uses an in-memory byte-array body handler, disables redirects, decodes the text convenience body as UTF-8, and adapts `sendAsync` through dependent stages. The core transport SPI has text and binary body fields, so streaming, cancellation, and body-presence semantics affect more than this provider.

## Goals / Non-Goals

**Goals:**
- Resolve redirect policy without leaking credentials between authorities.
- Establish a scalable body contract usable by all providers.
- Make charset, cancellation, and absent-versus-empty semantics explicit and testable.

**Non-Goals:**
- Follow arbitrary redirects for every HTTP method without policy checks.
- Change Matrix JSON from UTF-8.
- Add a third-party HTTP or streaming dependency.
- Follow redirects in the OkHttp and Apache HttpClient 5 transports. This remains open work, not covered by any change yet; they return the redirect response.

## Decisions

1. **Use an explicit redirect policy rather than enabling automatic redirects globally.** Media redirects are allowed by the protocol, but credentials must be scoped to the original authority unless explicitly approved. Validate redirect status, scheme, authority, and hop limits. Generic redirect behavior remains conservative.
2. **Treat streaming as a shared SPI design, not a JDK-only optimization.** Define ownership and lifecycle for stream/file-backed bodies first, then implement handlers in providers. Byte arrays remain suitable for small JSON bodies. Avoid introducing a mandatory stream consumption pattern without a clear close/cancel contract.
3. **Keep Matrix JSON UTF-8 and make generic text decoding media-type-aware.** Preserve raw bytes as the lossless representation. If charset is absent or invalid, apply one documented fallback rather than guessing inconsistently.
4. **Return a cancellation-aware future.** Link cancellation directly to the source JDK future and ensure completion transformations do not detach cancellation. Test cancellation before and during response processing.
5. **Specify empty-body normalization at the shared SPI boundary.** Preserve absent versus zero-length where available; where an implementation cannot distinguish them, normalize consistently and document that limitation.

## Risks / Trade-offs

- [Streaming introduces response resource ownership and leak risks] → Define who closes bodies, how cancellation closes them, and test cleanup on success, error, and cancellation.
- [Redirects can expose credentials or permit downgrade] → Reject cross-authority credential forwarding and insecure scheme transitions by default; test both.
- [Shared SPI evolution affects all providers and consumers] → Assess source/binary compatibility first and coordinate provider/TCK updates before release.

## Migration Plan

Introduce any new SPI body representation compatibly where possible, retaining existing byte-array/text access for small payloads during a deprecation window if needed. Update every provider and shared transport tests together. Roll back by keeping the legacy buffered path available; do not release a streaming contract until provider ownership and close semantics are verified.
