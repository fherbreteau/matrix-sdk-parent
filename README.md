# Matrix Java SDK

[![Build](https://github.com/fherbreteau/matrix-sdk-parent/actions/workflows/build.yml/badge.svg)](https://github.com/fherbreteau/matrix-sdk-parent/actions/workflows/build.yml)
[![Security Scanning](https://github.com/fherbreteau/matrix-sdk-parent/actions/workflows/security.yml/badge.svg)](https://github.com/fherbreteau/matrix-sdk-parent/actions/workflows/security.yml)
[![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=fherbreteau_matrix-sdk-parent&metric=alert_status)](https://sonarcloud.io/summary/new_code?id=fherbreteau_matrix-sdk-parent)
[![Coverage](https://sonarcloud.io/api/project_badges/measure?project=fherbreteau_matrix-sdk-parent&metric=coverage)](https://sonarcloud.io/summary/new_code?id=fherbreteau_matrix-sdk-parent)
[![Maven Central](https://img.shields.io/maven-central/v/io.github.fherbreteau/matrix-core)](https://central.sonatype.com/artifact/io.github.fherbreteau/matrix-core)

A modern Java library for interacting with a [Matrix](https://spec.matrix.org/) homeserver (Client-Server API), designed to fit into any Java application **without imposing a framework**, a JSON library or an HTTP client.

> Status: **under development** (`1.0.0-SNAPSHOT`). The public API is not frozen yet.

User documentation: <https://fherbreteau.github.io/matrix-sdk-parent/> (sources in [`matrix-docs`](matrix-docs/README.md)).

## Why this SDK?

- **Java 21+** — records, sealed interfaces, pattern matching, virtual threads.
- **Minimal dependencies** — the core relies only on `java.base` and `java.net.http`.
- **No coupling** with Spring, Reactor, RxJava or Netty.
- **Synchronous and asynchronous** — blocking API by default (a natural fit for virtual threads), a `CompletableFuture` variant, and background `/sync` processing.
- **Pluggable JSON** — Jackson 2, Jackson 3, Gson and JSON-B providers are implemented.
- **Pluggable HTTP** — JDK `HttpClient`, Apache HttpClient 5 and OkHttp transports are implemented.
- **Extensible through SPI** — implementations are discovered automatically with `ServiceLoader`, like JDBC drivers or SLF4J providers.
- **Stable public API** and strict compliance with the Matrix specification.

## Architecture

```text
matrix-sdk-parent
├── matrix-model         Data models (records) — no JSON dependency
├── matrix-core          Public API, SPI contracts, exceptions, services
├── matrix-http-jdk      JDK HttpClient transport (implemented)
├── matrix-http-okhttp   OkHttp transport (implemented)
├── matrix-http-apache5  Apache HttpClient 5 transport (implemented)
├── matrix-json-jackson2 Jackson 2 JSON codec (implemented; strict serialization context pending)
├── matrix-json-jackson3 Jackson 3 JSON codec
├── matrix-json-gson     Gson JSON codec
├── matrix-json-jsonb    JSON-B JSON codec
├── matrix-test          Shared test tooling (internal, not published)
├── matrix-tck           Technology Compatibility Kit (contracts the implementations of this repository must pass; not published)
└── matrix-docs          User documentation (project site on GitHub Pages)
```

**Current codec work:** Jackson 2 and Jackson 3 now use the shared, dependency-free model mapper in `matrix-core`; the Jackson 2 provider note describes its contract and the duplication-reduction follow-up for PR #29 is tracked in [shared JSON model mapping](docs/architecture/shared-json-model-mapping.md). Gson and JSON-B can consider adopting the helper in separate follow-up changes. The remaining event-specific strict Canonical JSON context is tracked in [the core JSON canonicalization plan](docs/architecture/core-json-canonicalization.md).

Dependency graph:

```text
            matrix-model
                 ▲
            matrix-core  ◄── SPI: JsonCodec, HttpTransport
          ▲      ▲      ▲
   matrix-http-*   matrix-json-jackson2/3, matrix-json-gson, matrix-json-jsonb
```

`matrix-model` and `matrix-core` have no third-party dependency. Each implementation (JSON or HTTP) is an optional module that registers its adapter through `META-INF/services`.

### Extension points (SPI)

| Contract | Package | Purpose |
|---|---|---|
| `JsonCodec` | `io.github.fherbreteau.matrix_client.core.codec` | JSON serialization / deserialization |
| `HttpTransport` | `io.github.fherbreteau.matrix_client.core.transport` | HTTP request execution |
| `MatrixAuthenticationProvider` | `io.github.fherbreteau.matrix_client.core.auth` | Authentication strategy (fixed token, username/password…) |

When a single `JsonCodec` / `HttpTransport` implementation is on the classpath, it is selected automatically. When several are present, the one to use must be set explicitly on the `MatrixClientFactory`.

## Quick start

### Dependencies

Pick one JSON codec **and** one HTTP transport:

```xml
<dependency>
    <groupId>io.github.fherbreteau</groupId>
    <artifactId>matrix-core</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
<dependency>
    <groupId>io.github.fherbreteau</groupId>
    <artifactId>matrix-json-jackson2</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
<dependency>
    <groupId>io.github.fherbreteau</groupId>
    <artifactId>matrix-http-jdk</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

Snapshots of `main` are published to GitHub Packages, which requires a token even to download: see [Use the published snapshots](matrix-docs/docs/installation.md#use-the-published-snapshots).

### Usage

```java
MatrixClient client = MatrixClientFactory.factory("https://matrix.example.org")
        .discover(true)                          // resolve through /.well-known/matrix/client
        .withUsernamePassword("alice", "secret") // or .withAccessToken("syt_...")
        .build();                                // codec and transport discovered by ServiceLoader

VersionsResponse versions = client.getVersions();
```

## Building

Requirements: JDK 21+. The Maven wrapper is included.

```bash
./mvnw clean verify                    # full build + tests
./mvnw -pl matrix-core -am test        # tests of a single module (and its dependencies)
```

On Windows, use `mvnw.cmd`. On Windows too, enable long paths before cloning (`git config --global core.longpaths true`): the source tree is deeper than the default 260-character limit allows in long parent directories.

Continuous integration runs on GitHub Actions: build and tests on JDK 21 and 25, Javadoc check, SonarCloud analysis (once the repository is public), CodeQL and Trivy security scanning. Releases to Maven Central are published by a two-step workflow. See [CI and release](docs/ci-and-release.md).

## Testing strategy

- **Unit tests** (JUnit 5, AssertJ): services, serialization, error handling, parsing.
- **TCK** (`matrix-tck`): abstract contracts (e.g. `JsonCodecContract`) extended for each implementation — every JSON and HTTP implementation must produce the same results.
- **Integration tests**: real or embedded Matrix homeserver, HTTP mocks — login, sync, sending messages, room creation, errors.
- **Version compatibility tests**: [Synapse](https://github.com/element-hq/synapse), the reference homeserver implementation, started with Testcontainers in several releases, to check the behaviour against each supported version of the specification. The releases to use are listed in the [Synapse compatibility matrix](docs/synapse-compatibility.md).
- **Regression tests**: the official JSON examples from the Matrix specification are kept as test fixtures.

## Compatibility

Supported homeservers: those implementing the Matrix specification **v1.10 or later** (reference version of the SDK: v1.19). See [server version compatibility](docs/architecture/server-version-compatibility.md) and the [Synapse compatibility matrix](docs/synapse-compatibility.md).

Public API stability is the top priority. Before changing a public model record, review all of the following:

1. **Source compatibility:** Does changing the canonical constructor or record components break callers that construct or deconstruct the record, or use its accessors?
2. **Binary compatibility:** Does the change remove or alter constructor, accessor, or other method descriptors used by already compiled clients?
3. **Equality and hash code:** Does the changed component set alter record equality or hash-code behavior in a way callers may rely on?
4. **Serialization compatibility:** Does the JSON shape, field naming, omission behavior, or decoded value change for existing clients or homeservers?
5. **Extension strategy:** Could the data be represented by an existing `otherProperties` map or an extension point instead of changing the record? If not, should the new shape use a distinct response/model type?

Optional wire fields do not make adding a record component automatically compatible: Java record constructors, accessors, equality, and hash code are part of the public API. Prefer extension maps where the protocol model allows extra fields; otherwise consider a new type or a separately reviewed breaking change. Record component changes require an explicit compatibility review and tests that make constructor/component and serialized-shape changes visible.

## Contributing

All project content is written in **English only**: code, Javadoc, comments, Markdown files, commit messages and issues.

### Code style

The code style is defined by the Eclipse formatter profile [`.vscode/java-formatter.xml`](.vscode/java-formatter.xml) and enforced with [Spotless](https://github.com/diffplug/spotless):

- every build checks the style during the `validate` phase, before compilation, and fails on any violation;
- `./mvnw spotless:apply` formats the whole code base.

After changing the formatter profile, run `./mvnw clean spotless:apply`: the Spotless cache in `target/` does not detect changes to the profile content.

Enable the pre-commit hook once after cloning, so that staged Java files are formatted automatically on each commit:

```bash
git config core.hooksPath .githooks
```

The hook refuses to commit a Java file that also has unstaged changes, to avoid committing them by accident: stage or stash them first.

## AI usage in this project

AI is not used as an automatic code generator, but as a software architect, reviewer, Matrix expert, test and documentation writer, and compatibility auditor.

| File | Purpose |
|---|---|
| [`ai-review.md`](ai-review.md) | Shared context prompt for every AI task |
| [`AGENTS.md`](AGENTS.md) | Instructions for any AI agent working on the repository |
| [`CLAUDE.md`](CLAUDE.md) | Claude Code entry point (imports `AGENTS.md`) |
| [`.claude/commands/`](.claude/commands) | Ready-to-use AI tasks |
| [`docs/architecture/`](docs/architecture) | Architecture analyses |

Commands available in Claude Code:

| Command | Task |
|---|---|
| `/review <file or package>` | Targeted code review (thread safety, performance, Matrix spec, compatibility, memory) |
| `/generate-tests <component>` | JUnit 5 test generation |
| `/audit-architecture <API or module>` | Public API audit |
| `/compat-check [git ref]` | Source / binary / serialization compatibility audit |
| `/matrix-spec <endpoint or event>` | Matrix specification compliance check |
| `/write-docs <module or package>` | User documentation writing |
| `/write-javadoc <file, package or module>` | Javadoc writing, with links to the Matrix specification |

These files are plain Markdown prompts: they can also be used with any other assistant.

## License

[Apache License 2.0](LICENSE).
