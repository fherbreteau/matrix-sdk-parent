# Spec Delta

## ADDED Requirements

### Requirement: Applications can drive user-interactive authentication as a flow
The SDK SHALL offer a flow over an operation that accepts authentication data, exposing the offered flows, completed stages and stage parameters, keeping the server `session`, and returning the operation result once the server accepts.

#### Scenario: Server asks for a stage
- **WHEN** the first attempt is answered 401 with flows and a session
- **THEN** the flow exposes them instead of failing

#### Scenario: Stage is submitted
- **WHEN** the application submits the data of the next stage
- **THEN** the operation is sent again with that data and the same session

#### Scenario: Last stage succeeds
- **WHEN** the server accepts the operation
- **THEN** the flow returns its result

#### Scenario: Human completes a stage in a browser
- **WHEN** the application asks for the fallback address of a stage
- **THEN** the SDK returns the `/auth/{authType}/fallback/web` address for the session

#### Scenario: Error unrelated to authentication
- **WHEN** the server answers with another error
- **THEN** the flow propagates the matching exception
