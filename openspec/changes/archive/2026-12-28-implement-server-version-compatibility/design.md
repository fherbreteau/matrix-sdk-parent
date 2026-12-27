# Design

## Context

See [proposal.md](proposal.md) for motivation. `docs/architecture/server-version-compatibility.md` defines the v1.10 minimum, discovery/login refresh timing, stable identifiers, removed-element fallbacks, open/closed value policy, and Testcontainers strategy. Runtime discovery and enforcement are not yet implemented. Logging and the representation of open values were decided during implementation (decisions 7 and 8).

## Goals / Non-Goals

**Goals:**
- Implement only settled version-compatibility behavior: version discovery, minimum check, stable feature requests, safe alternative retry, and unknown open-set preservation.
- Keep retry safety tied to `M_UNRECOGNIZED` so non-idempotent requests are not replayed after uncertain processing.
- Exercise behavior using advertised versions from actual test servers.

**Non-Goals:**
- Introduce wrapper types for open values.
- Implement application-service virtual-user `/versions` semantics until reference-server testing determines the correct behavior.
- Refuse features merely because a server does not advertise their introduction version.

## Decisions

1. **Build server metadata at client construction, then refresh after login.** No shared discovered context exists yet, so each client holds its own; application service mode has to move it into the shared context. Initial `/versions` is unauthenticated after discovery; successful login triggers authenticated refresh; token refresh does not. Keep user-dependent unstable feature data scoped to the authenticated session.
2. **Enforce only the minimum version at client construction.** Parse both global `vX.Y` and historical `rX.Y.Z` formats correctly; historical forms do not satisfy v1.10. Expose parsed information through the planned model/API.
3. **Send stable identifiers regardless of advertised version.** Use known post-FCP stable-identifier flags for warnings, never vendor-prefixed request forms. Warn for newer parameters that may be silently ignored; server responses remain authoritative.
4. **Retry alternatives only after proof of non-processing.** Retry once on `M_UNRECOGNIZED` where a specification alternative is defined; otherwise surface errors. Keep removed compatibility fields only for known cases documented by the architecture.
5. **Keep closed sets as enums and open sets as raw strings.** Do not invent fallback types or logging decisions; stop for separate design if the current model cannot preserve a specified open value without violating this contract.
6. **Use Testcontainers profiles and runtime `/versions` inspection.** Avoid hard-coded release-to-spec-version assumptions and keep ordinary `clean verify` usable without Docker.
7. **Log with `System.Logger`, one logger per class.** `WARNING` for a pre-stable feature, a parameter newer than the server and a retry after `M_UNRECOGNIZED`; `INFO` for the use of a removed or deprecated element; `DEBUG` for an unknown open-set value.
8. **Represent unknown open values as plain `String`.** No wrapper types; known values may be offered as constants. Only identifiers are logged when unknown (event type, message type, encryption algorithm, verification method, error code, login type, capability name, room version), at most 1000 distinct entries per JVM.

## Risks / Trade-offs

- [An incorrect version parser can reject a compatible server] → Test `vX.Y`, historical `rX.Y.Z`, malformed, and mixed version lists.
- [Unknown open values may currently fail in typed closed models] → Audit such fields and resolve representation before enabling runtime decoding paths.
- [Testcontainers depends on Docker and reference images] → Keep integration tests in the designated profile and document uncovered versions.

## Migration Plan

Runtime minimum enforcement and model/API exposure can change client construction behavior and public API. Review those compatibility effects before implementation. Introduce behavior behind tested discovery paths; no server-version refusal beyond the v1.10 minimum is allowed. Publish compatibility notes for servers below the minimum and any new version accessors.
