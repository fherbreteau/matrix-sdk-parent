# Proposal

## Why

Login with `m.login.application_service` is deferred, and `application-service-mode.md` states it must be added before the final version.

## What Changes

- Add an operation on `ApplicationService` that logs a user of its namespace in and returns a regular client with its own access token.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `sdk-api-and-models`: an application service can log a user in

## Impact

- `matrix-core`: `appservice.ApplicationService`.
- Offers one possible answer for `add-virtual-user-server-versions`.
- No new dependency.
