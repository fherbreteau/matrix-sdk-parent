# Tasks

## 1. Version Lookup and Feature Checks

- [ ] 1.1 Implement room-version sourcing from create/upgrade request values and `m.room.create` state, with room-ID caching and bounded cache policy; verify cache hits, misses, and concurrent lookup behavior.
- [ ] 1.2 Implement the accepted feature threshold table for knocking, join rules, and additional creators; verify boundary versions and pre-transport refusal with focused tests.
- [ ] 1.3 Implement unknown/unreadable version logging and request forwarding; verify no local refusal occurs when the version cannot be established.
- [ ] 1.4 Restrict checks to typed model contents and throw `RoomUpgradeRequiredMatrixException` with accepted code/context; verify raw maps bypass the typed check and warning includes upgrade guidance.

## 2. Tests and Documentation

- [ ] 2.1 Add core unit tests for each supported feature threshold, typed/raw distinction, and room-version cache; verify server request count and exception details.
- [ ] 2.2 Add reference-homeserver tests for assumed older-room join-rule behavior; verify actual server outcome before documenting it as certain.
- [ ] 2.3 Update room-version architecture and API Javadocs with actual cache and refusal behavior; verify Matrix v1.19 references and statuses are accurate.

## 3. Integration Verification

- [ ] 3.1 Run `./mvnw -pl matrix-core -am test` and verify core/upstream suites pass.
- [ ] 3.2 Run configured room-version Testcontainers tests for supported and unsupported room versions; verify local refusal and server interaction semantics.
- [ ] 3.3 Review all version-dependent endpoint paths, including create and upgrade, and verify unknown room versions still send requests.
