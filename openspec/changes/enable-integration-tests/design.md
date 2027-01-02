# Design

## Context

See `proposal.md` - Why. Relevant state of the code:

- `LoginMatrixAuthentication.userId()` fails before a login; the implementations call it before `buildAuthenticationHeaders(true)`, which logs in.
- `getCapabilities` and `getConfig` ask for optional authentication, so nothing logs in.
- `ModelJsonMapper` derives the `m.` wire names from component names.
- Each operation builds an `ApiCall` shared by the blocking and asynchronous forms, so one fix covers both.

## Goals / Non-Goals

**Goals:**

- Every integration test enabled, except for homeserver deviations.

**Non-Goals:**

- Configuring a TURN server (or other services) on the test homeserver.
- Tolerating responses that do not follow the specification.
- Removing the `whoAmI()` login steps of tests that still pass.

## Decisions

### 1. Log in before reading the user ID

Build the authentication headers first, then the path, at every `userId()` use in `internal`, not only those the tests reach. Making `userId()` log in itself was rejected: it changes the contract of the public `MatrixAuthentication`.

### 2. Complete `event_fields` on registration

`registerFilter` sends a copy of the filter whose `event_fields`, when present, also lists `type`, `content`, `event_id`, `sender`, `origin_server_ts` and `state_key`, without duplicates. No model changes; `getFilter` returns the completed list.

Alternative: accept missing event fields in the model records. Rejected by the maintainer: every application would have to handle `null`, against the model convention for required fields.

`content` is always added, because a content path such as `content.body` leaves events without that key with no `content` at all.

### 3. Change the two wrong return types

The SDK is unreleased (`1.0.0-SNAPSHOT`), so the methods are changed, not deprecated and duplicated. Compatibility: source and binary breaking for callers; serialization unaffected (`Tag` keeps its event form); an extension could not fix a wrong return type.

### 4. Keep the TURN server test disabled

The v1.19 `voip/turnServer` response requires all four properties and Synapse answers `{}`. The SDK keeps reporting a `CodecMatrixException`. The disabled reason becomes a server deviation; the inventory entry stays `known-failure` with that detail.

## Risks / Trade-offs

- [An enabled test fails further on, hidden by its first failure] -> Fix it under the same rule; revise this change first if it needs an API or design choice.
- [`event_fields` completion reduces the bandwidth saving, and content paths no longer narrow `content`] -> Document it on `registerFilter`.
- [Raw or foreign filters can still produce undecodable events] -> Documented limitation.
- [`getTurnServer` stays unverified against a real server] -> Unit test it with a spec-conformant response.
