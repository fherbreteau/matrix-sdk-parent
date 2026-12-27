# Proposal

## Why

The accepted server-version compatibility architecture defines runtime behavior for the v1.10 minimum, newer and unstable features, removed elements, and unknown values, but the current specification records this behavior as planned and does not capture its detailed requirements. Applications therefore cannot rely on the documented compatibility decisions.

## What Changes

- Discover and expose server versions at the agreed lifecycle points and enforce the v1.10 minimum.
- Send newer stable identifiers rather than locally refusing features; log pre-stable flags, newer parameters, and retained removed elements according to the accepted rules.
- Preserve unknown values for open sets and log them once per type/value; keep closed enums restricted to specification values.
- Add version-aware tests against configured reference homeservers and document limits where no matching server release exists.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `server-compatibility-and-sync`: Specify runtime version discovery, minimum enforcement, version-aware warnings and fallbacks, and unknown-value handling.
- `testing-and-conformance`: Specify compatibility testing across configured server versions and known coverage boundaries.

## Impact

Expected areas include `matrix-core` discovery/context/login flows, `matrix-model` version representations, endpoint metadata and logging, `matrix-test` Testcontainers infrastructure, Synapse compatibility documentation, and tests. API additions and runtime refusal below v1.10 require compatibility and failure-mode review.
