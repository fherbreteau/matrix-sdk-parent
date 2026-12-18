# Proposal

## Why

The repository has substantial architecture and user documentation but no durable OpenSpec capability specifications. A retrospective specification will establish a behavior-oriented baseline and make it clear which requirements are implemented, decided but incomplete, or deferred/open, so future changes can build on a shared and accurate reference.

## What Changes

- Create capability specifications organized by the project's major domains.
- Ground requirements and scenarios in the current source, tests, README, and architecture documentation.
- Explicitly label implementation status and distinguish shipped behavior from accepted plans and deferred or unresolved work.
- Avoid treating planned behavior as an existing guarantee.

## Capabilities

### New Capabilities
- `sdk-api-and-models`: Client-facing SDK API and Matrix model behavior.
- `http-transports`: Pluggable HTTP transport behavior and resource lifecycle.
- `json-codecs`: JSON codec SPI and provider behavior.
- `server-compatibility-and-sync`: Homeserver compatibility, synchronization, and version-sensitive behavior.
- `testing-and-conformance`: Shared test tooling, TCK, and integration/conformance strategy.
- `project-documentation`: User documentation and project guidance behavior.

### Modified Capabilities

None. The repository has no existing OpenSpec capability specifications.

## Impact

This change adds OpenSpec planning artifacts and capability specifications under `openspec/`. It does not modify production code, public APIs, dependencies, or runtime behavior. Source code and existing project documentation are the evidence used to describe implemented and planned behavior.
