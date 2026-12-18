# Design

## Context

See [proposal.md](proposal.md) for motivation. `docs/architecture/server-version-compatibility.md` defines the v1.10 minimum, discovery/login refresh timing, stable identifiers, removed-element fallbacks, open/closed value policy, and Testcontainers strategy. Runtime discovery and enforcement are not yet implemented; logging levels and open-value representation remain open and are excluded from this plan until decided.

## Goals / Non-Goals

**Goals:**
- Implement only settled version-compatibility behavior: version discovery, minimum check, stable feature requests, safe alternative retry, and unknown open-set preservation.
- Keep retry safety tied to `M_UNRECOGNIZED` so non-idempotent requests are not replayed after uncertain processing.
- Exercise behavior using advertised versions from actual test servers.

**Non-Goals:**
- Resolve logging API/levels or the public representation of unknown open values; these remain required design decisions before API freeze.
- Implement application-service virtual-user `/versions` semantics until reference-server testing determines the correct behavior.
- Refuse features merely because a server does not advertise their introduction version.

## Decisions

1. **Build shared server metadata into the discovered context, then refresh after login.** Initial `/versions` is unauthenticated after discovery; successful login triggers authenticated refresh; token refresh does not. Keep user-dependent unstable feature data scoped to the authenticated session.
2. **Enforce only the minimum version at client construction.** Parse both global `vX.Y` and historical `rX.Y.Z` formats correctly; historical forms do not satisfy v1.10. Expose parsed information through the planned model/API.
3. **Send stable identifiers regardless of advertised version.** Use known post-FCP stable-identifier flags for warnings, never vendor-prefixed request forms. Warn for newer parameters that may be silently ignored; server responses remain authoritative.
4. **Retry alternatives only after proof of non-processing.** Retry once on `M_UNRECOGNIZED` where a specification alternative is defined; otherwise surface errors. Keep removed compatibility fields only for known cases documented by the architecture.
5. **Keep closed sets as enums and open sets as raw strings.** Do not invent fallback types or logging decisions; stop for separate design if the current model cannot preserve a specified open value without violating this contract.
6. **Use Testcontainers profiles and runtime `/versions` inspection.** Avoid hard-coded release-to-spec-version assumptions and keep ordinary `clean verify` usable without Docker.

## Risks / Trade-offs

- [An incorrect version parser can reject a compatible server] → Test `vX.Y`, historical `rX.Y.Z`, malformed, and mixed version lists.
- [Warnings depend on unresolved logging choices] → Treat logging implementation as a prerequisite decision; do not claim the warning behavior is complete until chosen.
- [Unknown open values may currently fail in typed closed models] → Audit such fields and resolve representation before enabling runtime decoding paths.
- [Testcontainers depends on Docker and reference images] → Keep integration tests in the designated profile and document uncovered versions.

## Migration Plan

Runtime minimum enforcement and model/API exposure can change client construction behavior and public API. Review those compatibility effects before implementation. Introduce behavior behind tested discovery paths; no server-version refusal beyond the v1.10 minimum is allowed. Publish compatibility notes for servers below the minimum and any new version accessors.
