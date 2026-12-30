# Tasks

## 1. Policy

- [ ] 1.1 Add the public retry policy type and factory options with Javadoc; verify with unit tests of the bounds and the default of no retry.
- [ ] 1.2 Implement the decorator for blocking calls, reusing the existing delay parsing; verify with `TransportTester`-based tests for 429 then success, bound exceeded and missing delay.
- [ ] 1.3 Implement the asynchronous path with a delayed executor; verify that cancellation during the delay sends nothing.

## 2. Integration

- [ ] 2.1 Order the decorator with the token refresh and identity decorators; verify a 401 refresh followed by a 429 sends the refreshed token.
- [ ] 2.2 Expose the option on the application service builder; verify virtual user requests are retried with the same `user_id`.
- [ ] 2.3 Document the option in `matrix-docs/docs/guide/errors.md`, update `extension-api.md` and add a CHANGELOG line; verify `./mvnw clean verify` passes.
