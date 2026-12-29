# Spec Delta

## MODIFIED Requirements

### Requirement: The SDK targets homeservers implementing Matrix Client-Server API v1.10 or later
The SDK MUST target homeservers implementing v1.10 or later, with v1.19 as the current reference, and MUST refuse to build a client or an application service for a homeserver that advertises no such version. A virtual user client MUST use the versions read with that user's identity on first need; other application service clients use those read at creation.

#### Scenario: Application connects to a supported homeserver
- **WHEN** the homeserver advertises Matrix Client-Server API v1.10 or later
- **THEN** the SDK builds a client that communicates with that server

#### Scenario: Application connects to an unsupported homeserver
- **WHEN** the homeserver advertises no version v1.10 or later
- **THEN** building the client or the application service fails with `UnsupportedServerMatrixException`

#### Scenario: Application relies on complete version-aware behavior
- **WHEN** an operation depends on server-advertised specification versions
- **THEN** each client applies the version-aware behavior of this specification with the versions of its own user

#### Scenario: Virtual user client first needs the versions
- **WHEN** a virtual user client makes its first version-dependent operation
- **THEN** `/versions` is read once with the `user_id` of that user and reused afterwards

#### Scenario: Reading the versions of a virtual user fails
- **WHEN** that request fails
- **THEN** the client uses the versions of the application service and logs a warning
