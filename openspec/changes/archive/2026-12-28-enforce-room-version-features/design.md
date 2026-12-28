# Design

## Context

See [proposal.md](proposal.md) for motivation. `docs/architecture/room-version-features.md` provides accepted thresholds, operation scope, unknown-version behavior, warning/exception details, and caching requirements. It distinguishes room-version rules from homeserver specification-version compatibility.

## Goals / Non-Goals

**Goals:**
- Apply local checks only when the room version is known and the typed operation requests a feature unsupported by that version.
- Use request-supplied versions for create/upgrade operations and a room-ID cache for versions read from `m.room.create`.
- Preserve normal server handling for unknown versions and untyped raw content.

**Non-Goals:**
- Track room state or message history.
- Refuse unknown or unreadable room versions.
- Infer feature use from raw maps.

## Decisions

1. **Use a narrow feature table keyed by room version.** Encode the accepted thresholds: knocking v7+, restricted join rules v8+, `knock_restricted` v10+, additional creators v12+. Keep this separate from server `/versions` checks because room rules are immutable and independent.
2. **Determine version from the most authoritative available source.** Use `room_version` in create requests (or capability default where absent), `new_version` on upgrade, otherwise fetch the `m.room.create` event once and cache by room ID. Unknown/read failures log and allow request dispatch.
3. **Refuse before transport only for known unsupported typed values.** Throw `RoomUpgradeRequiredMatrixException` with the agreed SDK code and useful feature/version context; emit a warning with the room and required versions. Keep raw-map operations unchecked.
4. **Keep room-version caching bounded as an implementation decision while preserving the accepted cache semantics.** Define a safe bound/eviction policy during implementation; room version values are immutable, so eviction causes a refetch, not stale data. In application-service mode, the cache belongs to shared context once that mode exists.
5. **Do not require room-summary lookups for pre-membership checks.** Knocking frequently occurs before create-state access. Unknown version behavior remains send-and-log rather than silently assuming the oldest version.

## Risks / Trade-offs

- [A cache eviction can cause extra network requests] → Keep correctness independent of cache hits and test concurrent misses.
- [A failed version lookup may allow an unsupported request] → This is the accepted forward-compatible behavior; log the unknown state and surface any server error.
- [New room versions may add features] → Unknown versions are not assumed to support or reject; update the feature table with SDK support.

## Migration Plan

The API behavior is additive except for locally refusing typed requests known to be unsupported. Land the exception and tests with the checks. For behavior assumed by the architecture (older servers accepting ineffective join rules), verify against a reference homeserver before claiming that server-side outcome; local refusal thresholds remain based on the accepted design.
