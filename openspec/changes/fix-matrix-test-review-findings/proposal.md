# Proposal

## Why

The `matrix-test` review found a race between shared Synapse server acquisition and registry shutdown, plus a constructor failure path that can leave temporary configuration and registration files behind. These defects can make parallel tests flaky and accumulate sensitive temporary files after failed startup.

## What Changes

- Coordinate registry acquisition and shutdown with an explicit lifecycle protocol so callers never receive a closed server and every created server is closed or rejected deterministically.
- Ensure all unsuccessful `SynapseContainer` construction paths clean up the generated temporary directory, including failures before container startup.
- Preserve cleanup failures as suppressed exceptions on the original construction failure.
- Add deterministic concurrency and constructor-failure tests.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `testing-and-conformance`: Specify thread-safe shared test-server lifecycle and cleanup of temporary configuration on failed server construction.

## Impact

Expected changes are limited to `matrix-test` registry/container implementation and tests. No production SDK behavior or third-party dependency should change.
