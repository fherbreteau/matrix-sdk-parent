# Spec Delta

## ADDED Requirements

### Requirement: Knocks are checked with the room summary when needed
Before a knock, when the room version is not known otherwise, the SDK SHALL read it from the room summary of the room ID or alias, and SHALL send the knock when the summary gives no usable version.

#### Scenario: Knock by alias on an unsupported version
- **WHEN** the summary reports a room version without knocking
- **THEN** no knock is sent and `RoomUpgradeRequiredMatrixException` is thrown

#### Scenario: Server has no room summary
- **WHEN** the summary request fails
- **THEN** the knock is sent and the unknown version is logged
