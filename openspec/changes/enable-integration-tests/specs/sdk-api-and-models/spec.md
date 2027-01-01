# Spec Delta

## ADDED Requirements

### Requirement: Authenticated operations work as the first request of a client
An operation that the specification marks as authenticated, or that puts the user ID in its path, MUST establish the configured authentication before it builds the request, in its blocking and asynchronous forms.

#### Scenario: Server capabilities or media configuration is read first
- **WHEN** a client with password authentication has sent no request and reads the capabilities or the media configuration
- **THEN** it logs in and sends the request with the access token

#### Scenario: A user-scoped operation comes first
- **WHEN** a client that has sent no request registers a filter or writes account data
- **THEN** it logs in and uses the resulting user ID in the path

### Requirement: Valid homeserver responses and request forms are supported
The SDK MUST read and write the wire forms of the specification for the media configuration, room tags, key backup and message pagination.

#### Scenario: Upload limit is read
- **WHEN** the server answers with `m.upload.size`
- **THEN** the SDK returns that value

#### Scenario: Room tags are read
- **WHEN** the application reads the tags of a room
- **THEN** it receives each tag name with its order and other properties

#### Scenario: Key backup version is updated
- **WHEN** the server accepts the update with an empty object
- **THEN** the operation succeeds

#### Scenario: Keys of several rooms are stored
- **WHEN** the application stores the keys of several rooms
- **THEN** the request body holds them under `rooms`

#### Scenario: Latest messages are read
- **WHEN** the application reads messages without a `from` token
- **THEN** the request is sent without `from`

### Requirement: Room IDs without a server name can be joined
A reference to a room by ID or alias MUST accept the room ID forms of every room version.

#### Scenario: A room of version 12 is joined by its ID
- **WHEN** the application joins `!opaque_id` without a server name
- **THEN** the request is sent for that room

### Requirement: Registered filters keep events decodable
When a filter registered through the SDK restricts `event_fields`, the SDK MUST add the event fields it needs to decode the events. Filters given as raw JSON or registered by other clients are not changed.

#### Scenario: A filter selects only some fields
- **WHEN** the application registers a filter with `event_fields` of `type` and `content` and syncs with it
- **THEN** the events are decoded
