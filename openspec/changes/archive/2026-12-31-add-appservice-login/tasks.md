# Tasks

## 1. Login

- [x] 1.1 Add the operation with optional device ID and display name, with `@spec` tags; verify the request body and `as_token` header.
- [x] 1.2 Build the returned client on the shared context with refresh support and versions reread after login; verify tests.
- [x] 1.3 Add a Synapse application service test; verify it passes with the `synapse-integration` profile.
- [x] 1.4 Update `application-service-mode.md`, the guide, AGENTS.md known gaps and CHANGELOG; verify `./mvnw clean verify` passes.
- [x] 1.5 If `add-async-management-api` is already implemented, add the asynchronous variants of the new operations; verify its completeness test passes. (Not applicable: `add-async-management-api` is not implemented.)
