# Spec Delta

## ADDED Requirements

### Requirement: Applications can send timeline events of any type
The SDK MUST let an application send an event content as a timeline event of a room, using the content's event type and a caller-supplied transaction identifier.

#### Scenario: Application sends a custom event
- **WHEN** an application sends a custom content with a transaction identifier
- **THEN** the SDK sends it in canonical JSON to the send endpoint of the room for its event type and returns the event identifier

#### Scenario: Application sends an unregistered raw content
- **WHEN** an application sends an unknown-content value
- **THEN** the request carries its type and its raw content only

#### Scenario: Application passes a state event content
- **WHEN** the content is a state event content
- **THEN** the SDK fails with `IllegalArgumentException` without sending a request

#### Scenario: Homeserver rejects the event
- **WHEN** the homeserver returns an error response
- **THEN** the SDK throws the matching response exception
