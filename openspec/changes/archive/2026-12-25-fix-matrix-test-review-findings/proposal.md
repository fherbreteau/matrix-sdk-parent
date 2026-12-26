# Proposal

## Why

The `matrix-test` review found a race between shared Synapse server acquisition and registry shutdown, plus a constructor failure path that can leave temporary configuration and registration files behind. These defects can make parallel tests flaky and accumulate sensitive temporary files after failed startup.

## What Changes

- Coordinate registry acquisition and shutdown so acquisitions already in progress are registered before shutdown closes them, new acquisitions during shutdown fail clearly, and the registry reopens after `closeAll()` completes for a later JUnit session.
- Ensure every failed `SynapseContainer` construction after its temporary directory is created cleans that directory, including container factory/configuration failures before startup.
- Preserve cleanup failures as suppressed exceptions on the original construction failure.
- Add deterministic concurrency and constructor-failure tests.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `testing-and-conformance`: Specify thread-safe shared test-server lifecycle and cleanup of temporary configuration on failed server construction.

## Impact

Expected changes are limited to `matrix-test` registry/container implementation and tests. No production SDK behavior or third-party dependency should change.
