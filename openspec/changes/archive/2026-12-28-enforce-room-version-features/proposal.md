# Proposal

## Why

The accepted room-version design specifies local refusal of typed operations that a known room version cannot support, but the current specification only records that this behavior is implemented for a subset without defining the actual feature matrix or lookup rules. This leaves behavior and coverage requirements incomplete.

## What Changes

- Specify the supported room-version feature checks for knocking, join rules, and additional creators.
- Define version sources, caching by room ID, unknown-version behavior, warnings, and the `RoomUpgradeRequiredMatrixException` contract.
- Require checks only for typed contents and preserve request forwarding when the room version is unknown or unreadable.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `server-compatibility-and-sync`: Define room-version-dependent local enforcement separately from homeserver specification-version checks.

## Impact

Expected areas include `matrix-core` room operations and event/content mapping, room-version cache behavior, public exceptions, tests, and compatibility documentation. No new dependency is expected.
