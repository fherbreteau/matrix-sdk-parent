# Tasks

## 1. Plumbing

- [x] 1.1 Forward `supportsStreaming` and both streaming methods in every core decorator; verify tests for identity parameters and login handling on streamed requests.
- [x] 1.2 Refresh the token and replay only when the body can be sent again; verify a streamed upload answered 401 surfaces the error without a second send.

## 2. API

- [x] 2.1 Add the streaming download and thumbnail methods with `timeout_ms` and the deprecated-endpoint fallback; verify redirect, error-body and fallback tests.
- [x] 2.2 Add the streaming upload for both the direct and the two-step form; verify the stream is read once and not closed.
- [x] 2.3 Add a Synapse round-trip test with a large file; verify it passes with the `synapse-integration` profile.
- [x] 2.4 If `add-async-management-api` is already implemented, add the asynchronous variants of the new operations; verify its completeness test passes. (Not applicable: `add-async-management-api` is not implemented yet.)

## 3. Documentation

- [x] 3.1 Javadoc, a media section in the guide, `http-transport-contract.md` and CHANGELOG; verify `./mvnw clean verify` passes.
