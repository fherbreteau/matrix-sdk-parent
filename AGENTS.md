# Instructions for AI agents

Read [`ai-review.md`](ai-review.md) first (context and constraints).

## Branch and change workflow

- Start from an up-to-date `main` and create a dedicated branch for every change: `feat/<change-name>` or `fix/<change-name>`.
- Never commit or push directly to `main`; all changes, including editorial documentation, go through a pull request.
- Before changing code or software behavior, create and review a complete OpenSpec change: proposal, delta specs, design when applicable, and implementation tasks. Validate it before implementation, then implement only the approved plan.
- For urgent fixes, create a minimal valid OpenSpec plan before touching code; do not use post-hoc planning.
- Purely editorial documentation changes may omit OpenSpec, but still require a dedicated branch and pull request.
- Link the plan from the pull request and keep branch/plan names aligned where practical.

## Expected role

The AI is **not** an automatic code generator. It acts as:

- software architect
- reviewer
- Matrix expert
- test writer
- documentation writer
- compatibility auditor

Only modify production code when explicitly asked to. Tests and documentation may be written directly when that is the requested task.

## Java imports

When writing or modifying Java code, import every referenced class or interface and use its simple name. Use a fully qualified type name only when a name collision makes an import ambiguous; retain fully qualified names in string literals or other values where they are data rather than type references.

## Language

This is a public open-source project: **everything written in the repository must be in English**, even when the conversation with the user happens in another language. This covers:

- class, method, field and package names
- Javadoc and code comments
- exception and log messages
- test names and `@DisplayName` values
- Markdown files (README, documentation, prompts, architecture notes)
- commit messages

When reviewing, report any non-English content as a finding.

## Javadoc

- Every public and protected element of the public API has Javadoc.
- Data model classes (`matrix-model`) reference the Matrix specification section that defines them.
- Methods that call the homeserver reference the specification of every endpoint they call.
- References use the `@spec <url> <title>` block tag with a versioned URL (`https://spec.matrix.org/v1.x/...`), never `/latest/`.
- Elements added or changed after v1.10 of the specification (the minimum supported homeserver version) carry `@matrix.added v1.x` / `@matrix.changed v1.x <what>` (custom tags declared in the parent `pom.xml`). `@since` is reserved for the SDK version.

See `.claude/commands/write-javadoc.md` for the detailed rules.

## Build and tests

```bash
./mvnw clean verify                  # full build
./mvnw -pl matrix-core -am test      # one module and its dependencies
./mvnw -pl matrix-core test -Dtest=MatrixClientFactoryTest
```

On Windows: `mvnw.cmd`. JDK 21 required.

Code style: every build runs `spotless:check` (profile `.vscode/java-formatter.xml`) during `validate`, before compilation. After editing Java files, run `./mvnw spotless:apply` (or `-DspotlessFiles=<regex>` to limit it to the edited files) so that the build does not fail on formatting.

Coverage: `verify` writes JaCoCo reports (`target/site/jacoco/jacoco.xml`) and enforces at least 80% line coverage independently for every non-empty module. Empty placeholder modules are skipped until they contain production classes.

Javadoc: `./mvnw compile javadoc:javadoc` (the `compile` phase puts the upstream modules on the Javadoc classpath). `matrix-model` fails on any Javadoc warning (`failOnWarnings`); keep it that way. The parent Maven Javadoc configuration excludes `matrix-core`'s non-public `core.internal` packages.

CI and release (GitHub Actions, see [`docs/ci-and-release.md`](docs/ci-and-release.md)): `build.yml` (JDK 21 and 25, Javadoc check, SonarCloud only when the repository is public and `SONAR_TOKEN` is defined), `security.yml` (CodeQL, Trivy; CodeQL and the Security tab upload only when the repository is public), `pages.yml` (project site, only deployed when the repository is public), `prepare-release.yml` then `release.yml` (tag, then publication to Maven Central with the `release` profile of the parent POM). Every action is pinned to a full commit SHA. Each `CHANGELOG.md` entry is a single line under `[Unreleased]`.

Test tooling in place: JUnit Jupiter + AssertJ (versions managed in the parent `pom.xml`). Mockito is not declared: prefer the existing hand-written test doubles (`JsonCodecTester`, `TransportTester` in `matrix-core/src/test`) or propose adding Mockito with `test` scope.

## Code map

| Module | Content |
|---|---|
| `matrix-model` | Spec records and types, grouped by feature of the specification: identifiers in the root package (`UserId`, `RoomId`, `EventId`…); request and response bodies named `XxxRequest` / `XxxResponse` in `auth`, `account`, `discovery`, `capabilities`, `filter`, `sync`, `room` (and `room.alias`, `room.membership`, `room.directory`), `message`, `relations`, `search`, `space`, `profile`, `userdirectory`, `presence`, `push`, `receipt`, `typing`, `media`, `device`, `e2ee`, `admin`, `voip`, `openid`, `thirdparty`; events in `events.*` (`ClientEvent`, `events.state.*`). Components whose specification is unclear are typed `Object` with a `// SPEC-UNCLEAR:` comment. |
| `matrix-core` | `MatrixClient`, `MatrixClientFactory`, `appservice.ApplicationService`, `Synchronizer`, `RoomManagement`, `UserManagement`; SPI `codec.JsonCodec`, `transport.HttpTransport`, `auth.MatrixAuthenticationProvider`; exceptions `exception.*`; implementation in `internal.*` |
| `matrix-http-*` | HTTP transport implementations: `matrix-http-jdk` (JDK `HttpClient`), `matrix-http-okhttp` and `matrix-http-apache5`, all with streaming |
| `matrix-json-jackson2/3`, `matrix-json-gson`, `matrix-json-jsonb` | JSON codecs; `matrix-json-jackson2`, `matrix-json-jackson3`, `matrix-json-gson` and `matrix-json-jsonb` provide Jackson 2, Jackson 3, Gson and JSON-B implementations |
| `matrix-tck` | Abstract contracts every implementation must pass |
| `matrix-test` | Shared test tooling |
| `matrix-docs` | User documentation: MkDocs Material site published on GitHub Pages (`mkdocs.yml`, `docs/`, currently a skeleton). The code examples of the pages are not compiled by the build. Not published to Maven Central. |

Dependency rules (to be enforced):

- `matrix-model` → no dependency.
- `matrix-core` → `matrix-model` only.
- Implementation modules → `matrix-core` + **one** third-party library.
- Every implementation is registered in `src/main/resources/META-INF/services/<SPI interface>`.
- Anything in an `internal` package is not public API.

## Model conventions (`matrix-model`)

- Request and response bodies are records named `XxxRequest` / `XxxResponse`, grouped in packages by feature of the specification. Component names are the camelCase of the JSON names.
- Optional fields use boxed types (`Integer`, `Boolean`…), `null` meaning absent. Fields required since v1.10 or earlier are checked with `requireNonNull` in the compact constructor; fields required but added later are not, so that older servers never break decoding.
- A body whose only field is a scalar or a simple list is not part of `matrix-model`: its record lives in `matrix-core`, package `internal.model` (for example `RefreshRequest`, or `RoomIdBody` when several endpoints share the same body, named `XxxBody`), and the public API takes or returns the value of that field directly. A type that the public API exposes through that field (for example `account.IdServerUnbindResult`) stays in `matrix-model`. These internal records have no `requireNonNull` checks: `matrix-core` checks the value it exposes. Bare JSON arrays or maps, and bodies whose key name varies (`/profile/{userId}/{keyName}`), have no record at all. A single field holding a structure keeps its record in `matrix-model`.
- A closed set of values of the specification is a Java `enum`; an open set is a `String` ([decision 5](docs/architecture/server-version-compatibility.md#5-unknown-values-closed-sets-follow-the-specification-open-sets-are-logged)).
- A JSON object that allows extra keys keeps them in an `otherProperties` map; the JSON codecs flatten it when writing and fill it when reading ([`JsonCodec` contract](docs/architecture/event-content-typing.md#jsoncodec-contract-model-decoding-ordered-maps-for-event-contents)).
- A value that may have several JSON types is a sealed interface with one record per type (for example `push.PushValue` and `push.PushAction`).
- A component whose specification is unclear is typed `Object` with a `// SPEC-UNCLEAR:` comment explaining why.
- Several records sharing the fields of one specification definition implement a common interface (for example `room.RoomSummaryFields`), since records cannot inherit.

## Architecture documents

- [`docs/architecture/sync-async-endpoints.md`](docs/architecture/sync-async-endpoints.md) — classification of the Client-Server endpoints by the API shape to expose (synchronous, asynchronous, stateful flow, pagination).
- [`docs/architecture/application-service-mode.md`](docs/architecture/application-service-mode.md) — **accepted**, implemented except for AS login and the versions of a virtual user: the SDK as the Client-Server client of an application service (several virtual users at once).
- [`docs/architecture/extension-api.md`](docs/architecture/extension-api.md) — **open decision**: what `matrix-core` and the JSON codecs expose to add-on modules (e.g. Identity Service API). Must be decided before the public API is frozen.
- [`docs/architecture/server-version-compatibility.md`](docs/architecture/server-version-compatibility.md) — **accepted** design for homeservers implementing an older specification version: minimum v1.10, `/versions` read after discovery and again after each login (not after refresh), features newer than the server sent anyway (warning when advertised as pre-stable), removed elements kept and logged, closed sets as Java `enum`s, unknown values of open sets logged, Testcontainers tests. Some details still open.
- [`docs/architecture/event-content-typing.md`](docs/architecture/event-content-typing.md) — **accepted, partially implemented**: event records keep raw ordered content and the `EventMapper` converts content on demand. Model records and the mapper contract exist, `matrix-core` has the implementation, `JsonCodec` has the generic `TypeRef<T>` overload, and Jackson 2 and Jackson 3 are implemented. Both use the shared `ModelJsonMapper` in `matrix-core` for model-to-neutral-tree serialization and wire-name mapping; see [shared-json-model-mapping.md](docs/architecture/shared-json-model-mapping.md) for the in-progress deduplication work and later Gson/JSON-B adoption. Complete model wire-name/extra-property handling and consistent unknown/invalid event conversion behavior remain incomplete. See [core-json-canonicalization.md](docs/architecture/core-json-canonicalization.md) for the proposed next core work before another codec implementation.
- [`docs/architecture/core-json-canonicalization.md`](docs/architecture/core-json-canonicalization.md) — proposed next module task: implement the dependency-free shared Canonical JSON writer and strict serialization context in `matrix-core` before starting additional codec providers.
- [`docs/architecture/transport-resource-lifecycle.md`](docs/architecture/transport-resource-lifecycle.md) — accepted and partially implemented transport/client `AutoCloseable` lifecycle and ownership rules.
- [`docs/architecture/http-transport-contract.md`](docs/architecture/http-transport-contract.md) — body presence, charset, streaming, redirect and cancellation behaviour of the transports, with the support of each provider.
- [`docs/architecture/room-state-management.md`](docs/architecture/room-state-management.md) — **scope decided, design deferred**: no room state or message history kept by the initial SDK; a future separate, optional module, covering both `/sync` and application service mode (which work differently).
- [`docs/architecture/room-version-features.md`](docs/architecture/room-version-features.md) — **accepted**, implemented: operations that depend on the room version (knocking, restricted and `knock_restricted` join rules, additional creators) are checked against the version of the room, not the server versions, refused locally when it does not support them (`RoomUpgradeRequiredMatrixException`, `SDK_ROOM_UPGRADE_REQUIRED`), logged as `WARNING` with the hint that the room must be upgraded. Room version taken from the request (`createRoom`, `/upgrade`) or read once from `m.room.create` and cached by room ID; unknown or unreadable version → request sent and logged; only typed contents are checked.
- [`docs/architecture/exceptions.md`](docs/architecture/exceptions.md) — **accepted** exception hierarchy: `MatrixException` base with `errcode` and `error` (Matrix code when one fits, `SDK_` code otherwise), without HTTP status; `ResponseMatrixException` (HTTP status) for error responses, built by `matrix-core`; no exception for unsupported features (the request is sent); every exception named `*MatrixException`; `TransportMatrixException` only for communication failures; a single `CodecMatrixException` for blocking serialization and parsing failures; `UnsupportedServerMatrixException` below v1.10. Not implemented.
- [`docs/ci-and-release.md`](docs/ci-and-release.md) — GitHub Actions workflows, release procedure (Prepare Release then Release to Maven Central), secrets and one-time setup of GitHub, SonarCloud and Maven Central.
- [`docs/synapse-compatibility.md`](docs/synapse-compatibility.md) — Synapse releases and the specification versions they advertise; selects the Docker images for the version compatibility tests. Update it after each Synapse release that advertises a new version.

## Known gaps between the code and the project constraints

Keep them in mind during reviews; do not fix them unless explicitly asked.

- The endpoint API is mostly synchronous. `Synchronizer` has an asynchronous single-call `/sync`, but there is no background loop or general asynchronous management API yet. See [sync-async-endpoints.md](docs/architecture/sync-async-endpoints.md).
- Application service mode ([follow-up](docs/architecture/application-service-mode.md#follow-up)), required before the final version: `POST /login` with `m.login.application_service` is deferred, and virtual user clients use the server versions read for the application service.
- No `module-info.java`: the `internal` boundary is not enforced by JPMS yet.
- The Jackson 2, Jackson 3, Gson and JSON-B providers and the JDK, OkHttp and Apache HTTP transports exist. Remaining accepted designs are not yet implemented.
- `matrix-core` has no shared Canonical JSON writer or serialization strictness signal. Jackson 2 currently has a module-local canonical-style writer and permits finite decimals, but cannot enforce Canonical JSON integer-only restrictions only for event/signed objects while allowing finite floats in other bodies. The next planned work is in [core-json-canonicalization.md](docs/architecture/core-json-canonicalization.md).
- Server-version compatibility is implemented except for the versions of application service virtual users. The finalized exception hierarchy remains incomplete; see its architecture document. Room-version checks do not cover knocks by alias or raw contents such as `initial_state`.

## Predefined tasks

Task prompts live in `.claude/commands/` (usable as Claude Code commands or copied into another assistant):

- `review.md` — targeted code review
- `generate-tests.md` — JUnit 5 test generation
- `audit-architecture.md` — public API audit
- `compat-check.md` — compatibility audit
- `matrix-spec.md` — Matrix specification compliance
- `write-docs.md` — user documentation
- `write-javadoc.md` — Javadoc with Matrix specification references
