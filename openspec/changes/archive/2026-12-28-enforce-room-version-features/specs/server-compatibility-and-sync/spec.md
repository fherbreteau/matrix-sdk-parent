# Spec Delta

## ADDED Requirements

### Requirement: Typed room operations are checked against the room version
The SDK MUST refuse a typed room-version-dependent operation locally when the known room version does not support it, independently of the homeserver's advertised specification versions.

#### Scenario: Knock operation targets a known unsupported room version
- **WHEN** an application attempts a typed knocking operation for a room version below 7
- **THEN** the SDK sends no request and throws `RoomUpgradeRequiredMatrixException`

#### Scenario: Join rule is unsupported by the known room version
- **WHEN** typed room join-rule content requests `knock`, `restricted`, or `knock_restricted` below its supported room-version threshold
- **THEN** the SDK sends no request and throws `RoomUpgradeRequiredMatrixException`

#### Scenario: Additional creators target an unsupported room version
- **WHEN** typed create or upgrade content requests additional creators for a room version below 12
- **THEN** the SDK sends no request and throws `RoomUpgradeRequiredMatrixException`

### Requirement: Unknown room versions do not cause speculative local refusal
When the SDK cannot establish a room version, it MUST send the request and log the unknown or unreadable version rather than refusing based on an assumption.

#### Scenario: Room version is unknown or unreadable
- **WHEN** the SDK cannot read or recognize a room's version for a version-dependent operation
- **THEN** it sends the request and logs the unknown version

### Requirement: Room-version checks apply only to typed content
The SDK MUST apply room-version feature checks to typed model contents and MUST NOT infer feature usage from raw maps.

#### Scenario: Raw map contains an unsupported join-rule token
- **WHEN** an application sends room state as an untyped raw map
- **THEN** the SDK does not claim a local room-version check was performed

## REMOVED Requirements

### Requirement: Room-version-dependent operation enforcement is not yet implemented
**Reason**: Its title contradicts the implemented behavior, and the requirements added by this change replace it with the detailed rules.

**Migration**: None. The behavior it describes is kept by the added requirements.
