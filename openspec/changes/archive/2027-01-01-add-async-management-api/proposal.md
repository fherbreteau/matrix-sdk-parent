# Proposal

## Why

The project constraints ask for a synchronous and an asynchronous mode. Only `/sync` and the transport SPI are asynchronous; every management operation is blocking.

## What Changes

- Add an asynchronous view of the client, mirroring the management operations that complete with one result, as `CompletableFuture`.
- Build it on `Transport.executeAsync`, so that cancellation reaches the request.
- Keep the blocking API as the default, unchanged.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `sdk-api-and-models`: every management operation gets an asynchronous variant

## Impact

- `matrix-core`: new public asynchronous interfaces, request and response handling shared by both modes in `internal`.
- Large change in public surface; to be reviewed before the API is frozen.
- No new dependency.
