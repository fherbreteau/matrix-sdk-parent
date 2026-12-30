# Contributing to Matrix Java SDK

Thanks for taking the time to contribute! These guidelines explain how to report a problem, propose a change and get it merged.

## Code of conduct

This project and everyone participating in it is governed by our [Code of Conduct](CODE_OF_CONDUCT.md). By participating, you are expected to uphold it.

## How to contribute

All project content is written in **English only**: code, Javadoc, comments, Markdown files, commit messages and issues.

### Report a bug

[Open an issue](https://github.com/fherbreteau/matrix-sdk-parent/issues) with:

- the SDK version or commit, the Java version and the operating system;
- the HTTP transport and JSON codec in use;
- the homeserver implementation and version;
- the steps to reproduce, the expected behaviour and the actual one.

Remove access tokens, passwords, application service tokens and private message content from logs.

Do not report a security vulnerability in an issue: follow the [security policy](SECURITY.md).

### Suggest an enhancement

[Open an issue](https://github.com/fherbreteau/matrix-sdk-parent/issues) describing the use case and, when it applies, the section of the [Matrix specification](https://spec.matrix.org/v1.19/client-server-api/) involved. The [project scope and constraints](ai-review.md) tell what belongs in the SDK.

## Development setup

You need JDK 21 or later and Git. The Maven wrapper is included (`mvnw.cmd` on Windows). Docker is only needed for the Synapse integration tests.

```bash
git clone https://github.com/<your-account>/matrix-sdk-parent.git
cd matrix-sdk-parent
git remote add upstream https://github.com/fherbreteau/matrix-sdk-parent.git
git config core.hooksPath .githooks   # format staged Java files on commit
./mvnw clean verify                   # full build
```

## Making a change

1. Create a branch from an up-to-date `main`: `feat/<change-name>` or `fix/<change-name>`. Nothing is pushed directly to `main`.
2. For a change of code or behaviour, write an [OpenSpec](https://github.com/Fission-AI/OpenSpec) change under `openspec/changes/` (proposal, delta specs, design when needed, tasks) and check it with `openspec validate --all --strict` before writing code. Purely editorial documentation changes do not need one.
3. Implement the reviewed plan, with its tests and documentation.
4. Before archiving the OpenSpec change, verify the implementation against it: every task is done, every requirement and scenario of the delta specs is implemented and tested, and the code follows the design. Archive only when no gap remains.
5. Add one line under `[Unreleased]` in [CHANGELOG.md](CHANGELOG.md).
6. Open a pull request that links the OpenSpec change.

## Coding standards

- Java code style is enforced by Spotless: `./mvnw spotless:apply` formats the code base ([details](README.md#code-style)).
- Import every referenced type and use its simple name.
- Every public and protected element of the public API has Javadoc, with `@spec` links to the Matrix specification ([rules](.claude/commands/write-javadoc.md)).
- `matrix-model` and `matrix-core` take no third-party dependency. An implementation module depends on `matrix-core` and one library.
- A public API change states whether it breaks source, binary or serialization compatibility, and whether it could have been an extension.

## Tests

```bash
./mvnw -pl matrix-core -am test       # one module and its dependencies
./mvnw compile javadoc:javadoc        # Javadoc check
```

Tests use JUnit Jupiter and AssertJ. `./mvnw clean verify` requires at least 80% line coverage in every non-empty module. A new transport or codec passes the shared contracts of `matrix-tck`.

## Commit messages

Use `<type>: <subject>`, in the imperative mood, with `feat`, `fix`, `docs`, `test`, `refactor`, `perf` or `chore` as the type.

## Releases and continuous integration

See [CI and release](docs/ci-and-release.md).
