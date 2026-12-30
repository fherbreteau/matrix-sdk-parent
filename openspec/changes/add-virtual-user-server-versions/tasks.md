# Tasks

## 1. Evidence

- [ ] 1.1 Run test 5 of `server-version-compatibility.md` on the supported Synapse images; record the answers there. If identity assertion has no effect or is refused, stop and revise this change before going on.

## 2. Implementation

- [ ] 2.1 Read and cache the versions per identity lazily with a bounded cache; verify one request per user under concurrency and none at `client(userId)`.
- [ ] 2.2 Add the fallback and warning; verify with a failing transport.
- [ ] 2.3 Update `application-service-mode.md`, `server-version-compatibility.md`, AGENTS.md and CHANGELOG; verify `./mvnw clean verify` passes.
