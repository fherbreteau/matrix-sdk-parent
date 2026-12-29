## Why

Cancelling a buffered `executeAsync` of `Apache5HttpTransport` is sometimes ignored: the future is cancelled, but the client keeps the connection open and buffers the response until it ends or memory runs out. It shows up as intermittent failures of the cancellation contract tests in CI.

The cause is in Apache HttpClient 5.7 (the latest release): `AsyncConnectExec` registers the cancel handle of the connect operation after `connectEndpoint` returns. When the I/O reactor completes the connect first, this stale handle replaces the one of the exchange, and cancelling the request does nothing.

## What Changes

- The asynchronous client built by `Apache5HttpTransport` keeps its own handle on each exchange, and cancellation discards the connection through it.
- A regression test forces the race, so it no longer depends on timing.
- The limitation that remains for an injected asynchronous client is documented.

No public API change. The shared contract tests are unchanged.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `http-transports`: cancellation must reach the request even when it is issued while the connection is being established.

## Impact

`matrix-http-apache5`, `docs/architecture/http-transport-contract.md`, `CHANGELOG.md`.
