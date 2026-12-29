# Tasks

## 1. API

- [ ] 1.1 Add the listener, options and `AutoCloseable` handle to the public API with Javadoc; verify `./mvnw compile javadoc:javadoc` passes.

## 2. Loop

- [ ] 2.1 Implement token progression on an SDK-owned virtual thread using the asynchronous sync; verify with scripted transport tests that tokens chain and responses arrive in order.
- [ ] 2.2 Implement backoff with jitter, rate-limit delays and terminal errors; verify each with a controllable delay source, without real sleeps.
- [ ] 2.3 Implement shutdown from the handle and from `MatrixClient.close()`; verify the in-flight request is cancelled and no listener call follows.
- [ ] 2.4 Make each transport time out later than the requested long poll; verify with a long-poll contract test for every transport.
- [ ] 2.5 Keep the requests of the loop out of the client retry policy; verify that a 429 with a policy configured leads to one resend.

## 3. Integration

- [ ] 3.1 Refuse the loop for an application service sender client; verify the same local error as `sync`.
- [ ] 3.2 Add a Synapse integration test that receives a message through the loop; verify it passes with the `synapse-integration` profile.
- [ ] 3.3 Update `README.md`, `matrix-docs/docs/guide/sync.md`, `sync-async-endpoints.md`, AGENTS.md known gaps and CHANGELOG; verify `./mvnw clean verify` passes.
