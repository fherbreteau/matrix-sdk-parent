# Tasks

## 1. Shared HTTP Body Contract

- [ ] 1.1 Design and document the compatible streaming/file-backed body lifecycle in core transport SPI, including close, cancellation, and ownership; verify source/binary compatibility with a legacy provider fixture.
- [ ] 1.2 Define absent versus zero-length body semantics and charset rules in the transport contract; verify shared tests distinguish absent, empty, UTF-8 JSON, and declared non-UTF-8 text cases.

## 2. JDK Redirect and Cancellation

- [ ] 2.1 Implement safe redirect handling for media responses, validating scheme, authority, status, and hop policy; verify same-authority redirects work and cross-authority redirects never receive original authorization by default.
- [ ] 2.2 Link returned asynchronous future cancellation to the active JDK request and response body; verify cancellation terminates or requests termination of the underlying operation and avoids continued full buffering.
- [ ] 2.3 Implement streaming/file-backed body handling in JDK transport with deterministic cleanup; verify a large-body test consumes data without multiple full-size in-memory copies.

## 3. Provider and Conformance Alignment

- [ ] 3.1 Update all HTTP providers and shared transport tests for the agreed body and charset contract; verify provider conformance tests pass and lifecycle ownership is correct.
- [ ] 3.2 Update transport documentation with redirect, charset, cancellation, body-presence, and streaming limitations; verify documented behavior matches all providers.

## 4. Integration Verification

- [ ] 4.1 Run targeted JDK transport tests and shared transport conformance tests; verify redirects, cancellation, empty-body, and large-body cases pass.
- [ ] 4.2 Run `./mvnw -pl matrix-http-jdk -am test` and verify the JDK module plus dependencies pass.
- [ ] 4.3 Review transport API compatibility and confirm no credentials are forwarded across authorities in tests.
