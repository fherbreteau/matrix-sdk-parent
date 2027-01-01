# Proposal

## Why

The integration tests exist to verify that the SDK works with an existing homeserver, but they only exercise a few areas (versions, media transfer, joining, push rules, application service mode, room versions, admin invitations). Most Client-Server endpoints implemented by the SDK have never been sent to a real server, and nothing records which ones have.

This change builds the foundation for full coverage and tests everything a plain Synapse can answer.

## What Changes

- Add a coverage inventory listing every Client-Server endpoint of specification v1.19, each either tested or not tested with a reason, checked by the default build (without Docker).
- Add integration tests against Synapse, written through the SDK public API, for rooms, sessions and accounts, sync, push, user data, search and relations, spaces, media, and the end-to-end encryption key endpoints.
- Verify during the integration run that each endpoint declared as tested was really requested.
- Add test fixtures that declare what they need from the server and create their own uniquely named data, so that the tests can later run against an already running server.
- Add a small smoke scenario run with every HTTP transport and JSON codec pair.
- Run the integration tests in a dedicated CI job of the *Build* workflow, on pull requests, pushes to `main` and releases.
- Extend the test tooling as needed for these tests (shared server configuration, open registration).

No production code changes. Bugs found by the tests are fixed by separate changes.

Out of scope, left for later changes:

- Endpoints that need more Synapse settings (guests, registration tokens, TURN, URL preview, admin, login tokens).
- Endpoints that need companion services (email and phone validation, identity server, OAuth, SSO, third-party protocols).
- Running the tests against an already running server.
- Real Olm or Megolm cryptography, which the SDK does not implement.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `testing-and-conformance`: adds requirements for the endpoint coverage inventory, the integration coverage of a plain homeserver, server portability of the tests, and provider smoke coverage.

## Impact

- `matrix-test`: new test sources and resources; limited changes to the Synapse extension and its configuration.
- CI: `.github/workflows/build.yml` gains a job; because *Release* calls this workflow, a failing integration test also blocks publication.
- Documentation: `matrix-test/README.md`, `docs/synapse-compatibility.md`, `docs/ci-and-release.md`, `AGENTS.md`.
- Integration runs need Docker and take longer. `./mvnw clean verify` still works without Docker.
- No public API change in the SDK modules and no new dependency.
