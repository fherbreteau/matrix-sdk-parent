# Spec Delta

## ADDED Requirements

### Requirement: Application-service clients share infrastructure and retain immutable identities
The SDK MUST allow an application-service owner to create clients for the sender or virtual users while sharing connection infrastructure; each returned client's identity MUST be immutable and independent of thread or executor context.

#### Scenario: Application creates clients for concurrent virtual users
- **WHEN** an application service creates clients for multiple users and uses them concurrently
- **THEN** each request carries only its client's identity while sharing the configured transport, codec, and discovery infrastructure

#### Scenario: Application creates a virtual-user client
- **WHEN** the application requests a client for a user and optional device
- **THEN** client creation performs no network I/O and returns a client with that fixed identity

### Requirement: Application-service operations follow the Client-Server extension rules
The SDK MUST apply application-service identity, registration, ping, directory, timestamp, and endpoint-specific restrictions as defined by the accepted application-service design.

#### Scenario: Virtual-user request is sent
- **WHEN** an application-service client invokes an eligible Client-Server endpoint
- **THEN** the request includes the corresponding `user_id` and optional `device_id` identity parameters

#### Scenario: Application-service client invokes sync as sender
- **WHEN** the sender client without a virtual `user_id` invokes `/sync`
- **THEN** the SDK rejects the call locally before sending a request

#### Scenario: Application service publishes its room directory
- **WHEN** the application service publishes a room with a visibility
- **THEN** the SDK sends the application-service directory endpoint using the configured application-service token

#### Scenario: Application-service client asks for mutual rooms
- **WHEN** an application-service client, sender or virtual user, asks for the rooms shared with another user
- **THEN** the SDK rejects the call locally before sending a request, because the endpoint uses the `user_id` query parameter of identity assertion for the other user
