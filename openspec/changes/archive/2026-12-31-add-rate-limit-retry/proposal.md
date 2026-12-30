# Proposal

## Why

Any endpoint can answer 429 `M_LIMIT_EXCEEDED`. The SDK exposes the delay through `RateLimitMatrixException` but never retries, so every application writes its own policy. `docs/architecture/extension-api.md` records the retry policy as not implemented.

## What Changes

- Add an opt-in retry policy for rate-limited requests, configured on `MatrixClientFactory` and on the application service builder.
- Apply it to blocking and asynchronous calls, honouring `retry_after_ms` and `Retry-After`, with bounded attempts and waiting time.
- Keep the current behaviour when no policy is configured.
- Limit the policy to calls the application makes directly: the sync loop and the send queue keep their own retries.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `sdk-api-and-models`: applications can configure retries of rate-limited requests

## Impact

- `matrix-core`: factory options, a transport decorator in `internal`, application service builder.
- Prerequisite of `add-managed-sync-loop` and `add-event-send-queue`, which reuse the delay computation.
- No change to `matrix-model`, the codecs or the transports. No new dependency.
