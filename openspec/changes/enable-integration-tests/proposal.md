# Proposal

## Why

The Synapse integration tests disable 10 tests, and most of them hide SDK defects: operations that fail as the first request of a client, cannot read valid responses or send malformed bodies. A test must stay disabled only when the homeserver deviates from the Matrix specification.

## What Changes

- `capabilities` and the media configuration are requested with the access token, logging in first when needed.
- Filter, account data, room tag and the other operations that put the user ID in the path work as the first request of a client.
- The media upload limit is read from `m.upload.size`.
- `RoomIdOrAlias` accepts room IDs without a server name (room version 12 and later).
- `getMessages` no longer requires `from`.
- `registerFilter` adds to `event_fields` the event fields that the SDK needs to decode events.
- Key backup room keys of several rooms are sent under `rooms`.
- **BREAKING**: `getRoomTags` returns `Map<String, Tag.TagInfo>` instead of `Map<String, Tag>`, blocking and asynchronous.
- **BREAKING**: `updateKeyBackupVersion` returns nothing (`void` / `CompletableFuture<Void>`) instead of `KeyBackupVersionResponse`.
- Nine tests are enabled. The TURN server test stays disabled: without a TURN server Synapse answers `{}`, while the specification requires `username`, `password`, `uris` and `ttl`. Its reason and the inventory entry say so.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `testing-and-conformance`: an integration test may be disabled only for a homeserver deviation from the specification.
- `sdk-api-and-models`: behaviour of the operations listed above.

## Impact

- `matrix-core` (management interfaces, their asynchronous views, implementations, JSON name mapping), `matrix-model` (`RoomIdOrAlias`).
- `matrix-test` tests and `coverage/endpoints.txt`; unit tests and TCK where wire forms change.
- `CHANGELOG.md`, Javadoc. The two breaking changes affect only the unreleased `1.0.0-SNAPSHOT`.
- No new dependency.
