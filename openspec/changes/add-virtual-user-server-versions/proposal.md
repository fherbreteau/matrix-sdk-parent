# Proposal

## Why

Virtual user clients of an application service use the versions read for the application service, although `unstable_features` can differ per user. The design leaves the mechanism open until tested.

## What Changes

- Test `/versions` with identity assertion against Synapse, then read the versions per virtual user on first use and cache them.
- Keep `client(userId)` free of network I/O.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `server-compatibility-and-sync`: virtual user clients use their own server versions

## Impact

- `matrix-core`: `internal.ServerCompatibility`, `MatrixContext`.
- One extra request per virtual user, on first use.
- No new dependency.
