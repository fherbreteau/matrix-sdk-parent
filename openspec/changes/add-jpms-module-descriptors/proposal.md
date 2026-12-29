# Proposal

## Why

No module has a `module-info.java`, so nothing enforces that `internal` packages are private. AGENTS.md lists this as a known gap.

## What Changes

- Add a module descriptor to every published module, exporting only public packages and declaring the service providers and consumers.
- **BREAKING** for applications on the module path that use an `internal` package.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `sdk-api-and-models`: published modules enforce their public boundary

## Impact

- Every published module, the Javadoc and packaging configuration.
- Class path applications are unaffected.
