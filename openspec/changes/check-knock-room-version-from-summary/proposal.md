# Proposal

## Why

The room-version check of knocking reads `m.room.create`, which a user who has not joined usually cannot read, and it is skipped for knocks by alias. It therefore rarely applies.

## What Changes

- When the version is unknown, read it from the room summary, which accepts a room ID or an alias and works before joining.
- Check knocks by alias as well.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `server-compatibility-and-sync`: knocking is checked by ID and by alias using the room summary

## Impact

- `matrix-core`: `internal.RoomVersions`.
- One more request before some knocks.
- No new dependency.
