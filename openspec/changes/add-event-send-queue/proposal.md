# Proposal

## Why

Sending is synchronous and the application supplies the transaction ID. Interactive applications need ordered, automatic resending, described as a dedicated component in `sync-async-endpoints.md` and not implemented.

## What Changes

- Add an in-memory send queue per room that generates transaction IDs, preserves order and resends with the same ID after transient failures.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `sdk-api-and-models`: events can be queued for ordered, retried sending

## Impact

- `matrix-core`: new public queue built on the existing send operations.
- Depends on `add-rate-limit-retry`.
- No new dependency.
