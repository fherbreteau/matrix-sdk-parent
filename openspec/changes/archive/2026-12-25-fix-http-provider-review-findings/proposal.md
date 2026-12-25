# Proposal

## Why

The Apache and OkHttp reviews found resource leaks in discovered transports, unbounded buffering/copying of large media responses, and incorrect charset decoding for non-UTF-8 text. Apache's async adapter also blocks the common fork-join pool and does not propagate cancellation to the blocking request.

## What Changes

- Make all three transports (JDK, Apache, OkHttp) close the underlying client they own, including clients passed to transport constructors; keep `MatrixClient.close()` from closing an explicitly injected transport.
- Add a backward-compatible streaming API for media uploads and downloads while retaining buffered `Request`/`Response` for small bodies; streams are caller-owned and caller-closed. Extend the transport TCK to validate the new shared streaming contract.
- Decode Matrix JSON as UTF-8, honor valid declared charsets for other textual bodies, and fall back to UTF-8 when the charset is absent or invalid.
- Follow media download and thumbnail redirects in the Apache and OkHttp transports, with the policy of the JDK transport, shared through `matrix-core`.
- Replace Apache's blocking common-pool async adapter with its native async client and propagate cancellation to the active request.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `http-transports`: Specify provider resource release, streamed request/response consumption, charset handling, asynchronous non-blocking execution, cancellation propagation, and shared transport conformance.

## Impact

Expected changes are in `matrix-http-apache5`, `matrix-http-okhttp`, the shared core transport response contract, provider tests, and transport documentation. A shared streaming SPI change must be compatibility-reviewed and applied consistently to JDK, Apache, and OkHttp transports. No new dependency is anticipated.
