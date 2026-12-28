# Design

## Context

See [proposal.md](proposal.md) for motivation. The accepted application-service design in `docs/architecture/application-service-mode.md` is detailed, including immutable identity, shared infrastructure, endpoint rules, and explicit deferred decisions. Existing core clients currently couple identity and configured infrastructure; AS mode requires the shared context/client split.

## Goals / Non-Goals

**Goals:**
- Implement the accepted shared-context and immutable-client-identity architecture.
- Preserve the existing regular-user API and reuse endpoint implementations where possible.
- Keep virtual-user creation free of network I/O and safe across executor hops.
- Verify Matrix-specific identity and endpoint constraints against v1.19 and targeted reference-server tests.

**Non-Goals:**
- Implement the homeserver-to-application-service API.
- Implement `POST /login` with `m.login.application_service` or resolve virtual-user-specific `/versions` behavior in this first scope; those remain explicit follow-ups.
- Replace the existing user authentication SPI with identity assertion.

## Decisions

1. **Split immutable shared context from immutable request identity.** Build discovery, codec, transport, server versions, room version cache, and event mapper once; each regular or AS `MatrixClient` refers to that context and a fixed identity. This avoids duplicate discovery and keeps thread identity out of `ThreadLocal`/`ScopedValue` state.
2. **Keep AS operations on a separate owner type.** `ApplicationService` creates clients and exposes service-level registration/ping/directory operations; the regular `MatrixClient` API remains meaningful and unchanged for normal clients. Rejected alternatives include per-method identity parameters, deriving identities from a client, and a transport decorator, all of which obscure endpoint rules or expand unrelated API.
3. **Centralize identity query construction.** One internal transport decorator per identity appends `user_id` and optional `device_id` to every authenticated request; only the specified send/state endpoints accept `ts`. Authentication remains the fixed AS token in the bearer header and does not become identity state.
4. **Enforce known endpoint restrictions locally, defer uncertain server behavior.** `/sync` requires a virtual user; account management is blocked for the first version per accepted decision. `GET /mutual_rooms` is blocked on every AS client, sender included: it already uses `user_id` for the other user, so one request cannot carry both meanings. Do not implement deferred AS login or version semantics until reference-server results are available.
5. **Share thread-safe providers.** Require transport and codec providers used in the shared context to be safe for concurrent use; verify each implementation/test double used by the SDK satisfies that contract.

## Risks / Trade-offs

- [A shared context may expose mutable state across virtual users] → Keep identity separate and immutable; audit every request path and concurrent test for identity leakage.
- [The specification's account-management boundary is not enumerated] → Keep the accepted first-version block and make reference-homeserver testing a follow-up before changing it.
- [New public types and factory methods affect future compatibility] → Review public API/Javadocs and avoid changing existing regular-client signatures.
- [Virtual-user version data may differ by identity] → Leave it unresolved in this scope and do not claim per-user version correctness.

## Migration Plan

This is additive before the first non-snapshot release. Existing regular-client construction and behavior remain unchanged. Applications opt into AS mode through the new application-service factory path. Validate authentication header and identity query behavior against local integration tests and reference homeserver tests; do not enable deferred login or virtual-user versions until separately designed.
