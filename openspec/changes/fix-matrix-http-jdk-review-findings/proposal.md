# Proposal

## Why

The JDK transport review found that permitted media redirects are not followed, media responses are fully buffered and copied, non-UTF-8 text is decoded incorrectly, asynchronous cancellation may leave the request running, and empty-body presence is lost. These gaps affect protocol interoperability, memory use, and the generic transport contract.

## What Changes

- Follow redirects safely for media transfers without leaking authorization across authorities; define a controlled redirect policy.
- Add or define streaming/file-backed response handling for large bodies and avoid redundant full-body copies; if deferred, establish a documented payload limit and clear SPI limitation.
- Preserve UTF-8 decoding for Matrix JSON while providing predictable charset handling for generic textual responses.
- Propagate cancellation from the returned asynchronous operation to the underlying JDK request.
- Specify and test the distinction between an absent response body and an explicitly empty binary body, consistently across transports.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `http-transports`: Define redirect safety, response-body memory/streaming semantics, charset behavior, cancellation propagation, and empty-body representation.

## Impact

Expected areas include `matrix-http-jdk`, the `matrix-core` transport request/response SPI, other transport providers and their tests if the shared contract changes, and the HTTP transport conformance tests. Streaming and SPI changes may affect public API compatibility and must be assessed before implementation; no third-party dependency is presumed.
