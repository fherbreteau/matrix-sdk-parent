# Spec Delta

## ADDED Requirements

### Requirement: Application-service sync requires a virtual user identity
An application-service `/sync` request MUST include a virtual user's `user_id`; the sender-localpart identity alone is insufficient.

#### Scenario: Virtual-user client performs sync
- **WHEN** an application-service client with a `user_id` performs `/sync`
- **THEN** the request includes that virtual-user identity

#### Scenario: Sender client performs sync
- **WHEN** an application-service sender client without a virtual `user_id` attempts `/sync`
- **THEN** the SDK rejects the operation before sending a request

## MODIFIED Requirements

### Requirement: The SDK targets homeservers implementing Matrix Client-Server API v1.10 or later
The SDK MUST target homeservers implementing v1.10 or later, with v1.19 as the current reference, and MUST refuse to build a client or an application service for a homeserver that advertises no such version. Application service clients MUST use the versions read when the application service is created. Reading the versions of each virtual user is not yet covered.

#### Scenario: Application connects to a supported homeserver
- **WHEN** the homeserver advertises Matrix Client-Server API v1.10 or later
- **THEN** the SDK builds a client that communicates with that server

#### Scenario: Application connects to an unsupported homeserver
- **WHEN** the homeserver advertises no version v1.10 or later
- **THEN** building the client or the application service fails with `UnsupportedServerMatrixException`

#### Scenario: Application relies on complete version-aware behavior
- **WHEN** an operation depends on server-advertised specification versions
- **THEN** user clients apply the version-aware behavior of this specification, and application service clients apply it with the versions read for the application service, not those of each virtual user
