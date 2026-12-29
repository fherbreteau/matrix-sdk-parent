# Tasks

## 1. Coverage inventory

- [ ] 1.1 List every Client-Server endpoint of specification v1.19 in the inventory resource with its status, and verify the count and paths against the specification's endpoint index
- [ ] 1.2 Add the Docker-free inventory test (format, statuses, `@spec` anchors of `matrix-core`) and verify it fails when an entry or its detail is removed

## 2. Test foundation

- [ ] 2.1 Resolve meta-annotations of `@EnableMatrix` in the extension and verify with unit tests
- [ ] 2.2 Write the setting that open registration needs when `userRegistration` is on, verify with unit tests and by starting such a server
- [ ] 2.3 Add the baseline annotation, the feature requirements and the fixtures (clients, users, rooms), and verify that a test registers two users through the SDK and that a missing feature skips with its name
- [ ] 2.4 Add the recording transport and the per-class verification, and verify with Docker-free tests of path matching, streaming preservation and a missing endpoint failing

## 3. Rooms

- [ ] 3.1 Test creation, aliases, directory visibility and public rooms, and verify the integration run and inventory check pass
- [ ] 3.2 Test membership (invite, join, knock, leave, kick, ban, unban, forget) with two users, and verify likewise
- [ ] 3.3 Test events (send, state, redaction, event, context, messages, members, timestamp lookup, summary, initial sync, reports, upgrade), and verify likewise

## 4. Sessions, accounts and server information

- [ ] 4.1 Test versions, capabilities, discovery, login flows, authentication metadata and support documents, recording as `pending` what the baseline does not serve, and verify the run passes
- [ ] 4.2 Test registration, availability, login, refresh, logout, whoami, password change, deactivation, OpenID token and third-party identifier listing, and verify the run passes
- [ ] 4.3 Test devices, including deletion with user-interactive authentication, and verify the run passes

## 5. Sync, push and user data

- [ ] 5.1 Test sync (initial, incremental, asynchronous), filters, receipts, read markers and typing, and verify the run passes
- [ ] 5.2 Test push rules, pushers and notifications, and verify the run passes
- [ ] 5.3 Test profile, presence, account data, room tags, user directory, mutual rooms and user reports, and verify the run passes

## 6. Search, relations, spaces, media and other endpoints

- [ ] 6.1 Test message search, relations, threads and space hierarchy, and verify the run passes
- [ ] 6.2 Test media configuration, upload (including reserved content URI), download and thumbnail, and verify the run passes
- [ ] 6.3 Test the calling and third-party endpoints that answer on the baseline, mark the others `pending`, and record the existing application service tests in the inventory

## 7. End-to-end encryption endpoints

- [ ] 7.1 Test device key upload, query, claim, changes and to-device messages between two devices, and verify the run passes
- [ ] 7.2 Test cross-signing key and signature upload with JDK Ed25519 signatures, and verify the server reports no signature failure
- [ ] 7.3 Test key backup versions and room keys, and verify the run passes

## 8. Providers, CI, documentation and final checks

- [ ] 8.1 Add the smoke scenario for every transport and codec pair, and verify all pairs run
- [ ] 8.2 Add the `integration` job to `.github/workflows/build.yml`, describe it in `docs/ci-and-release.md` and `AGENTS.md`, and verify it passes on the pull request and runs the Synapse tests
- [ ] 8.3 Update `matrix-test/README.md` (running the tests, inventory, baseline, adding a test) and the tested coverage in `docs/synapse-compatibility.md`, and verify the documented command runs as written
- [ ] 8.4 Verify `./mvnw clean verify` passes without Docker, the `synapse-integration` profile passes twice with no skipped new test except declared known failures, and no inventory entry is left as `pending` for the baseline
- [ ] 8.5 List the SDK defects and missing endpoints found, each as a known failure or `not-implemented` entry, for separate changes

## Workflow follow-up

- Decide whether to add the integration check to the ruleset protecting `main`.
