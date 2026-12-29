# Proposal

## Why

Every transport can stream bodies, but `MediaManagement` only takes and returns whole `String` or `byte[]` bodies, and the authentication and identity decorators of `matrix-core` do not forward streaming. Large media cannot be transferred with bounded memory through the client.

## What Changes

- Add streaming download and thumbnail operations and a streaming upload to `MediaManagement`.
- Forward streaming through the transport decorators of `matrix-core`.
- Expose the `timeout_ms` parameter of downloads and thumbnails.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `sdk-api-and-models`: media can be transferred as streams through the client

## Impact

- `matrix-core`: `MediaManagement`, a closeable public download result, decorators in `internal` and `auth`.
- No change to the transports. No new dependency.
