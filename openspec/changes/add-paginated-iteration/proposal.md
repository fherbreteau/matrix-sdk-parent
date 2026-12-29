# Proposal

## Why

Paginated endpoints return one page per call. `sync-async-endpoints.md` recommends a lazy iterator, which does not exist, so each application handles tokens itself.

## What Changes

- Add lazy page streams for room messages, relations, threads, space hierarchy, public rooms (both forms), mutual rooms, notifications and search.
- Keep the single-page methods.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `sdk-api-and-models`: paginated endpoints can be read as lazy streams

## Impact

- `matrix-core`: default methods on the management interfaces and on `MatrixClient`.
- No new dependency.
