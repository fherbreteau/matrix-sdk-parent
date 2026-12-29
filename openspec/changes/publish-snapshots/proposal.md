## Why

Snapshot artifacts are not available from any remote repository: trying the current development version requires building the project locally. Publishing each successfully built `main` to the GitHub Packages Maven registry makes it consumable without a release.

## What Changes

- Add a `Publish Snapshot` workflow that runs after a successful `Build` of a push to `main` and deploys the snapshot to the GitHub Packages Maven registry of the repository.
- Attach source and Javadoc jars to the snapshots, with a `snapshot` profile in the parent POM.
- Publish the same modules as a release: not `matrix-test` or `matrix-tck`.
- Never publish a release version to GitHub Packages (the *Prepare Release* commit on `main`).
- Document how to consume the snapshots, including the authentication GitHub Packages requires.

The Maven Central release process is unchanged: no change to `release.yml`, `prepare-release.yml`, `build.yml` or the `release` profile.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `testing-and-conformance`: snapshots of `main` are published to GitHub Packages.

## Impact

New `.github/workflows/snapshot.yml`; `snapshot` profile in the parent `pom.xml`; `docs/ci-and-release.md`, `README.md`, `matrix-docs/docs/installation.md`, `CHANGELOG.md`. No public API, serialization or binary compatibility impact.
