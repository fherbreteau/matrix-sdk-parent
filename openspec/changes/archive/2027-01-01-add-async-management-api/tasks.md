# Tasks

## 1. Foundation

- [x] 1.1 Extract request building and response mapping of one management implementation so both modes share it; verify its existing tests pass unchanged.
- [x] 1.2 Add the asynchronous view and the first interface with cancellation propagation through dependent futures; verify success, error and cancellation tests.

## 2. Coverage

- [x] 2.1 Add the variants for user, user data, account, device and profile operations; verify per-operation tests.
- [x] 2.2 Add the variants for room, space, search, directory and push operations, including room-version checks without blocking; verify per-operation tests.
- [x] 2.3 Add the variants for encryption, media, presence, third party, admin, VoIP, client and application service operations; verify per-operation tests.
- [x] 2.4 Add a test that fails when a blocking operation with one result has no asynchronous variant, including operations added by other changes; verify it passes.

## 3. Documentation

- [x] 3.1 Javadoc with the same `@spec` tags, a guide page, `sync-async-endpoints.md`, AGENTS.md known gaps and CHANGELOG; verify `./mvnw clean verify` and `./mvnw compile javadoc:javadoc` pass.
