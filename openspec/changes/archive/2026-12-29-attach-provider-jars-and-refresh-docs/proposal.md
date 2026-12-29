## Why

The GitHub release only attaches the jars of `matrix-model` and `matrix-core`, although the HTTP transports and JSON codecs are published with them. Several specifications and documents also describe an older state of the project: providers, shared transport contracts, strict Canonical JSON and repository visibility.

## What Changes

- Attach the jars of the HTTP transports and JSON codecs to the GitHub release.
- Correct the stale statements of the README, the user documentation, the CI and release documentation, the architecture documents and `AGENTS.md`.
- Use the actual name of the transport SPI, `Transport`, in the current documents. The dated plans of `docs/plans/` are historical and unchanged.
- Correct the main specifications, and split a requirement that fails `openspec validate --all --strict` because of its length.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `testing-and-conformance`: the GitHub release attaches the jars of every published module; `matrix-tck` has HTTP transport contracts.
- `project-documentation`: the README no longer has the listed overstatements.
- `sdk-api-and-models`: the collection immutability requirement is shortened, with the same behaviour.

## Impact

`.github/workflows/release.yml` and documentation. No public API, serialization or binary compatibility impact. The Maven Central publication is unchanged.
