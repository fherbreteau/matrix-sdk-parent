# Tasks

## 1. Version Model and Discovery

- [x] 1.1 Add version parsing/comparison for `vX.Y` and historical `rX.Y.Z`; verify ordering, malformed values, and that historical versions do not satisfy v1.10.
- [x] 1.2 Add `/versions` discovery after well-known resolution and enforce the v1.10 minimum; verify supported clients proceed and unsupported clients fail with the specified exception.
- [x] 1.3 Refresh versions after successful login but not token refresh, and expose version data through the agreed public API; verify unauthenticated/authenticated request order and accessor behavior.

## 2. Version-Aware Request and Value Behavior

- [x] 2.1 Implement stable-identifier sending, known pre-stable warnings, and newer-parameter warnings without local suppression; verify requests use stable forms and server errors remain surfaced.
- [x] 2.2 Implement removed-element compatibility handling and alternative retry only after `M_UNRECOGNIZED`; verify retry occurs at most once and is not attempted after ambiguous/non-idempotent failures.
- [x] 2.3 Audit open-set fields and ensure unknown values are retained/logged once while closed enums remain specification-limited; verify unknown values do not fail unrelated response decoding.

## 3. Compatibility Test Infrastructure and Documentation

- [x] 3.1 Extend configured Testcontainers/Synapse tests to read `/versions` and exercise version-aware behavior; verify tests remain opt-in and default `clean verify` works without Docker.
- [x] 3.2 Update the Synapse compatibility matrix and compatibility documentation with tested versions and explicit coverage gaps; verify no unsupported version claims are made.
- [x] 3.3 Resolve logging API/levels and open-value representation as prerequisite design decisions before implementing those portions; verify decisions align with existing dependency and API constraints.

## 4. Integration Verification

- [x] 4.1 Run `./mvnw -pl matrix-core -am test` and verify core/upstream tests pass.
- [x] 4.2 Run the version compatibility Testcontainers profile on available reference images; verify `/versions`-derived behavior matches actual servers.
- [x] 4.3 Review compatibility behavior against Matrix v1.19 and v1.10 minimum, then verify documentation and Javadocs state version introduction accurately.
