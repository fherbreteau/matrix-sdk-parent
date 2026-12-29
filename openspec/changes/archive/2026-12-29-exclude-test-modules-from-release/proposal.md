## Why

The `excludeArtifacts` list of the `release` profile was removed in #40, so a release would also publish `matrix-test` and `matrix-tck` to Maven Central. These modules are not meant to be published: `matrix-tck` only holds test sources, and `matrix-test` is internal test tooling. Maven Central publications cannot be removed. The release documentation and workflow comment still describe the old list.

## What Changes

- Exclude `matrix-test` and `matrix-tck` from the Maven Central publication in the `release` profile.
- Keep publishing `matrix-sdk-parent`, `matrix-model`, `matrix-core`, the HTTP transports and the JSON codecs.
- Correct the release documentation, the workflow comment and the changelog entry.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `testing-and-conformance`: the internal test modules are not published.

## Impact

Parent `pom.xml`, `release.yml` (comment only), `docs/ci-and-release.md`, `CHANGELOG.md`. No public API, serialization or binary compatibility impact. The assets of the GitHub release are unchanged.
