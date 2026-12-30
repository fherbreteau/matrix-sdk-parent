# Spec Delta

## ADDED Requirements

### Requirement: Applications can queue events for ordered sending
The SDK SHALL offer a queue that sends the events of a room in submission order, assigns one transaction identifier per event, reuses it on every attempt and completes a future with the event identifier.

#### Scenario: Transient failure
- **WHEN** a send fails to reach the server or is rate limited
- **THEN** it is sent again with the same transaction identifier before any later event of the room

#### Scenario: A retry policy is also configured
- **WHEN** a queued event is rate limited on a client with a retry policy
- **THEN** only the queue sends it again

#### Scenario: Permanent failure
- **WHEN** the server refuses an event
- **THEN** its future fails and the next event is sent

#### Scenario: Several rooms
- **WHEN** one room is waiting to retry
- **THEN** events of other rooms keep being sent

#### Scenario: Queue is closed
- **WHEN** events are still pending
- **THEN** their futures complete exceptionally and no further request is sent
