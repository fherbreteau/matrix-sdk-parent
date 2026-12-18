# Tasks

## 1. Shared Context and Authentication

- [ ] 1.1 Split shared immutable connection context from per-client immutable request identity; verify regular-client construction behavior and shared discovery with focused core tests.
- [ ] 1.2 Correct and test application-service bearer-token authentication and shared context initialization; verify requests target the discovered homeserver rather than the pre-discovery URL.
- [ ] 1.3 Document and test thread-safety requirements for shared transports/codecs; verify concurrent requests do not mix request identity or response data.

## 2. Application-Service API and Endpoint Rules

- [ ] 2.1 Add the application-service owner and lightweight `senderClient` / virtual-user client factories; verify client creation performs no network I/O and identities are immutable.
- [ ] 2.2 Add application-service user registration, ping, and room-directory operations with their models; verify request paths, body fields, and application-service authentication with local HTTP tests.
- [ ] 2.3 Add identity query parameters and optional device identity to eligible Client-Server requests, plus `ts` only for send/state endpoints; verify endpoint-specific request construction and non-AS rejection of timestamps.
- [ ] 2.4 Require a virtual-user identity for `/sync` and block the agreed account-management operations for AS clients; verify local failures occur before transport execution.

## 3. Tests and Documentation

- [ ] 3.1 Add concurrent multi-user tests proving request identities remain isolated across executor hops; verify no `ThreadLocal` or mutable identity context is used.
- [ ] 3.2 Add reference-homeserver tests for AS endpoint behavior, especially account-management restrictions and device assertion behavior; record unresolved cases without claiming them as implemented.
- [ ] 3.3 Update application-service architecture and user/API documentation to distinguish implemented features from deferred AS login and virtual-user `/versions`; verify documented behavior matches tests.

## 4. Integration Verification

- [ ] 4.1 Run `./mvnw -pl matrix-core -am test` and verify core/upstream suites pass.
- [ ] 4.2 Run configured application-service Testcontainers tests and verify all supported identity and endpoint scenarios pass.
- [ ] 4.3 Review public API compatibility and Javadocs for every new public/protected element; verify regular-user APIs remain usable unchanged.
