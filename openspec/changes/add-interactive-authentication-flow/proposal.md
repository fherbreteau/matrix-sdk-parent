# Proposal

## Why

Several operations require User-Interactive Authentication. The SDK throws `AdditionalAuthenticationRequiredMatrixException` and leaves the application to chain the stages and the `session` by hand.

## What Changes

- Add a stateful flow object for any operation that accepts authentication data: current flows, completed stages, parameters, next submission.
- Give the web fallback address of a stage.
- Report an error without authentication flows, on any operation using User-Interactive Authentication (third-party identifier bind, delete and unbind included), as its matching exception instead of a decoding failure.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `sdk-api-and-models`: user-interactive authentication can be driven as a flow

## Impact

- `matrix-core`: new public flow type built on the existing exception and `AuthenticationData`.
- No new dependency.
