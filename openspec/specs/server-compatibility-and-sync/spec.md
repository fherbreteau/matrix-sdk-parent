# server-compatibility-and-sync Specification

## Purpose

Describes how the SDK communicates with Matrix homeservers across supported specification versions and how synchronization is exposed to applications.

## Requirements

### Requirement: The SDK targets homeservers implementing Matrix Client-Server API v1.10 or later
Project compatibility target: The SDK MUST target homeservers implementing v1.10 or later, with v1.19 as the current reference. Runtime server-version compatibility enforcement is not implemented: the client does not discover `/versions`, enforce the minimum, or apply version-aware behavior. `UnsupportedServerMatrixException` exists, but its presence does not imply that clients currently reject unsupported servers.

#### Scenario: Application connects to a supported homeserver
- **WHEN** the homeserver implements Matrix Client-Server API v1.10 or later
- **THEN** the SDK targets communication with that server

#### Scenario: Application relies on complete version-aware behavior
- **WHEN** an operation depends on server-advertised specification versions
- **THEN** the application must not assume the planned version checks and warnings are fully implemented

### Requirement: Newer and unstable features are not silently suppressed based on server versions
Project decision (not implemented): The SDK MUST send stable identifiers for features newer than advertised versions, surface server errors, and warn about unstable-feature advertisements and newer parameters. The client currently does not discover or apply advertised server versions and unstable-feature flags, so it does not provide these warnings or version-aware handling.

#### Scenario: Client sends a newer stable feature
- **WHEN** an application uses a feature newer than the server's advertised stable versions
- **THEN** the planned behavior is to send the stable feature identifier and surface any server error

### Requirement: Single-call synchronization and managed synchronization are distinct
Implemented: The SDK MUST provide a single `/sync` call, including an asynchronous form. Planned: a managed loop MUST handle since-token progression, reconnection, and rate limiting.

#### Scenario: Application performs one synchronization request
- **WHEN** an application invokes the implemented single-call sync operation
- **THEN** it receives the result of that request

#### Scenario: Application expects automatic repeated synchronization
- **WHEN** an application expects the SDK to manage a background sync loop
- **THEN** that behavior is not currently provided

### Requirement: Room-version-dependent operation enforcement is not yet implemented
Status: implemented for supported typed room-version-dependent operations. The SDK MUST check the relevant room version and refuse unsupported operations locally with `RoomUpgradeRequiredMatrixException`; this is not a general guarantee for untyped or unknown room data, and is separate from homeserver specification-version checks.

#### Scenario: Application uses a supported typed room-version-dependent operation
- **WHEN** a typed operation is unsupported by the target room version
- **THEN** the SDK refuses it locally with `RoomUpgradeRequiredMatrixException` before sending the request

#### Scenario: Application uses untyped or unknown room data
- **WHEN** the SDK cannot establish the room version or inspect the relevant data as a supported typed value
- **THEN** local refusal is not guaranteed

### Requirement: Rate-limit retry delays are parsed without overflow
The SDK MUST parse numeric HTTP `Retry-After` values and convert seconds to milliseconds without arithmetic overflow. It MUST reject negative Matrix `retry_after_ms` values rather than exposing them as retry delays.

#### Scenario: Numeric Retry-After exceeds the parser's numeric range
- **WHEN** a server returns a digit-only delta-seconds value too large for signed 64-bit parsing
- **THEN** the SDK exposes a non-negative saturated delay rather than failing or producing a shorter delay

#### Scenario: Numeric Retry-After exceeds millisecond multiplication range
- **WHEN** a server returns a parsed delta-seconds value whose multiplication by 1000 would overflow
- **THEN** the SDK exposes a non-negative saturated delay rather than a negative or shortened delay

#### Scenario: Retry delay is within representable range
- **WHEN** a server returns a numeric delta-seconds value whose millisecond conversion is representable
- **THEN** the SDK exposes the exact converted delay

#### Scenario: Matrix retry_after_ms is negative
- **WHEN** a server returns a negative Matrix `retry_after_ms` value
- **THEN** the SDK rejects the invalid delay with a `CodecMatrixException` (`SDK_BAD_RESPONSE`) instead of exposing a negative retry interval

#### Scenario: HTTP-date Retry-After is in the past
- **WHEN** a server returns a valid HTTP date earlier than the current time
- **THEN** the SDK exposes zero delay
