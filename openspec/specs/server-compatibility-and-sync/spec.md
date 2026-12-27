# server-compatibility-and-sync Specification

## Purpose

Describes how the SDK communicates with Matrix homeservers across supported specification versions and how synchronization is exposed to applications.

## Requirements

### Requirement: The SDK targets homeservers implementing Matrix Client-Server API v1.10 or later
The SDK MUST target homeservers implementing v1.10 or later, with v1.19 as the current reference, and MUST refuse to build a client for a homeserver that advertises no such version. Application service clients are not yet covered.

#### Scenario: Application connects to a supported homeserver
- **WHEN** the homeserver advertises Matrix Client-Server API v1.10 or later
- **THEN** the SDK builds a client that communicates with that server

#### Scenario: Application connects to an unsupported homeserver
- **WHEN** the homeserver advertises no version v1.10 or later
- **THEN** building the client fails with `UnsupportedServerMatrixException`

#### Scenario: Application relies on complete version-aware behavior
- **WHEN** an operation depends on server-advertised specification versions
- **THEN** user clients apply the version-aware behavior of this specification, and application service clients are not yet covered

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

### Requirement: Homeserver specification versions are discovered and the minimum is enforced
The SDK MUST read server versions after discovery and after each successful login, expose the resulting version information, and refuse client construction when no advertised version meets v1.10.

#### Scenario: Server advertises v1.10 or later
- **WHEN** the discovered homeserver advertises at least one version v1.10 or later
- **THEN** client construction may continue and the version information is available to the client

#### Scenario: Server advertises no supported version
- **WHEN** the discovered homeserver advertises no version at or above v1.10
- **THEN** client construction fails with `UnsupportedServerMatrixException`

#### Scenario: Login succeeds or token refresh occurs
- **WHEN** a user successfully logs in or refreshes an access token
- **THEN** versions are reread after login but are not reread after refresh

### Requirement: Newer features are sent using stable identifiers with compatibility warnings
The SDK MUST NOT locally suppress a feature solely because the server does not advertise its introduction version; it MUST send stable identifiers, surface server errors, and warn for known unstable stable-identifier flags or parameters newer than the server.

#### Scenario: Server does not advertise a feature version
- **WHEN** an application invokes a feature newer than all advertised stable versions
- **THEN** the SDK sends the request with stable identifiers and surfaces the server response

#### Scenario: Parameter may be ignored by older server
- **WHEN** a request includes a parameter newer than the server's advertised versions and no version-independent rule applies
- **THEN** the SDK logs a warning before sending it

### Requirement: Removed elements and alternatives follow safe compatibility rules
The SDK MUST retain required removed elements for older servers and MUST retry with an alternative only when an `M_UNRECOGNIZED` response proves the original request was not processed.

#### Scenario: Removed element is required by an older server
- **WHEN** an operation needs a removed wire element to work with an older supported server
- **THEN** the SDK retains and sends that element and logs its use

#### Scenario: Alternative retry is safe
- **WHEN** the server returns `M_UNRECOGNIZED` and the specification defines an alternative form
- **THEN** the SDK retries once using the alternative

### Requirement: Unknown open-set values are retained
The SDK MUST preserve unknown values of open protocol sets; closed specification sets remain represented only by their defined enum values.

#### Scenario: Unknown open-set value is received
- **WHEN** a response holds a value of an open set that the SDK does not know
- **THEN** the value is retained as raw data and decoding does not fail

### Requirement: Unknown identifiers are logged once
The SDK MUST log each distinct unknown event type, message type, encryption algorithm, verification method, error code, login type, capability name and room version once. Other open-set fields are not logged. The memory of logged values MUST be bounded.

#### Scenario: Unknown identifier is received repeatedly
- **WHEN** the same unknown identifier is decoded more than once
- **THEN** it is logged once for that kind and value

#### Scenario: The bound is reached
- **WHEN** the memory of logged values is full
- **THEN** further unknown identifiers are retained without being logged
