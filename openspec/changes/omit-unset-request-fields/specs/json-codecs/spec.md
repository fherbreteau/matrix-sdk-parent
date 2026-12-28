## ADDED Requirements

### Requirement: Codecs omit unset components of SDK records
Every JSON codec MUST leave out an unset component of a record defined by the SDK, at any depth. It MUST write `null` for a component the specification requires even when `null`, for a value that stands for an explicit JSON `null`, for a map entry and for a list element. Records defined outside the SDK MUST keep writing unset components as `null`.

#### Scenario: Request body with unset optional fields
- **WHEN** a room creation or registration request is serialized with only some fields set
- **THEN** the JSON holds only the set fields

#### Scenario: Pusher deletion
- **WHEN** a pusher request with no kind is serialized
- **THEN** the JSON holds `"kind": null` and no other unset field

#### Scenario: Explicit null values
- **WHEN** the preference to use no identity server, or a null push value, is serialized
- **THEN** its key is present with the JSON value `null`

#### Scenario: Null inside a map or list
- **WHEN** event content or extra properties hold a `null` entry, or a list holds a `null` element
- **THEN** the entry or element is written as `null`
