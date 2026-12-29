# Spec Delta

## ADDED Requirements

### Requirement: Application services can log in a user of their namespace
The SDK SHALL log a user in with `m.login.application_service`, authenticated by the application service token, and return a client that uses the issued access token without identity assertion.

#### Scenario: Login succeeds
- **WHEN** the application service logs a namespaced user in
- **THEN** the returned client sends requests with the new token and no `user_id` parameter

#### Scenario: Server has no legacy authentication API
- **WHEN** the server answers `M_APPSERVICE_LOGIN_UNSUPPORTED`
- **THEN** the SDK throws a response exception carrying that code

#### Scenario: Returned client is closed
- **WHEN** the application closes it
- **THEN** the shared transport of the application service stays open
