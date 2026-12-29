# Tasks

## 1. Flow

- [ ] 1.1 Add the public flow type and its creation from an operation; verify single-stage, multi-stage, failed-stage and unrelated-error tests.
- [ ] 1.2 Add the fallback address and completion by session only; verify the address encoding.

## 2. Verification

- [ ] 2.1 Cover device deletion, password change, account deactivation, registration, third-party addition and cross-signing upload; verify one test each.
- [ ] 2.2 Add a Synapse test deleting a device with a password stage; verify it passes with the `synapse-integration` profile.
- [ ] 2.3 Update `matrix-docs/docs/guide/authentication.md`, `sync-async-endpoints.md` and CHANGELOG; verify `./mvnw clean verify` passes.
