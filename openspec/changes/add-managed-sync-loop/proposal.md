# Proposal

## Why

The specification of the SDK requires a background `/sync` loop, marked planned and not implemented. Applications must currently chain `since` tokens, reconnect and back off themselves.

## What Changes

- Add a sync loop started from `Synchronizer`, with `since` progression, long polling, backoff, rate-limit handling and clean shutdown.
- Deliver responses to an application listener, one at a time.
- Keep the single-call operations unchanged.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `sdk-api-and-models`: a managed background sync loop becomes available
- `server-compatibility-and-sync`: managed synchronization is implemented

## Impact

- `matrix-core`: `Synchronizer`, a new public listener and handle, `internal` loop.
- Depends on `add-rate-limit-retry` for delay handling.
- No new dependency.
