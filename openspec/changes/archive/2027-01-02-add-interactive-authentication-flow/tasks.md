# Tasks

## 1. Flow

- [x] 1.1 Add the public flow type and its creation from an operation; verify single-stage, multi-stage, failed-stage and unrelated-error tests.
- [x] 1.2 Add the fallback address and completion by session only; verify the address encoding.

## 2. Verification

- [x] 2.1 Cover device deletion, password change, account deactivation, registration, third-party addition and cross-signing upload; verify one test each.
- [x] 2.2 Cover device deletion with a password stage against Synapse through the flow, reusing the device test of `client-server-integration-tests` (its task 4.3) if it exists; verify it passes with the `synapse-integration` profile.
- [x] 2.3 Update `matrix-docs/docs/guide/authentication.md`, `sync-async-endpoints.md` and CHANGELOG; verify `./mvnw clean verify` passes.
- [x] 2.4 Once the endpoint inventory of `client-server-integration-tests` exists, record the fallback endpoint in it, as tested or with a reason; verify the default build passes.
