# Proposal

## Why

The accepted application-service design requires the SDK to act as a Client-Server API client for multiple virtual users while sharing transport, codec, discovery, and retry infrastructure. This capability is not represented in the current specifications or implemented in the SDK, blocking its intended application-service bot use case.

## What Changes

- Add an application-service owner that shares immutable connection context and creates lightweight clients with immutable virtual-user/device identity.
- Support application-service token authentication, user registration, ping, room directory publication, identity query parameters, and timestamp massaging on the specified send/state endpoints.
- Enforce endpoint-specific constraints such as requiring a virtual user for `/sync`; block account management endpoints on application-service clients for the first version pending reference-server verification.
- Defer application-service login and virtual-user-specific `/versions` semantics as explicit follow-up items until the specified compatibility checks are complete.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `sdk-api-and-models`: Add an application-service owner and immutable per-identity Matrix clients.
- `server-compatibility-and-sync`: Specify application-service identity requirements for sync and shared server-version behavior where established.
- `http-transports`: Require shared transport and codec use to be safe for concurrent virtual-user requests.

## Impact

Likely impact includes `matrix-core` factory/context/request construction, authentication, endpoint APIs and models, transport/codec SPI documentation, and application-service integration tests. No new dependency is anticipated. Public API and thread-safety guarantees require compatibility review before implementation.
