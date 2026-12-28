## ADDED Requirements

### Requirement: Requests use the specified endpoint path
The SDK MUST send requests to the path the specification gives for the endpoint, including a trailing slash.

#### Scenario: All push rules are retrieved
- **WHEN** an application retrieves the push ruleset
- **THEN** the request path is `/_matrix/client/v3/pushrules/`
