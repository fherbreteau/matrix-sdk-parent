# Proposal

## Why

Several operations require User-Interactive Authentication. The SDK throws `AdditionalAuthenticationRequiredMatrixException` and leaves the application to chain the stages and the `session` by hand.

## What Changes

- Add a stateful flow object for any operation that accepts authentication data: current flows, completed stages, parameters, next submission.
- Give the web fallback address of a stage.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `sdk-api-and-models`: user-interactive authentication can be driven as a flow

## Impact

- `matrix-core`: new public flow type built on the existing exception and `AuthenticationData`.
- No new dependency.
