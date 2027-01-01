# Design

## Context

Management implementations build a request, call `Transport.execute` and map the response in one method. Some do several calls (room-version lookup, media fallback). `sync-async-endpoints.md` leaves the shared execution design open.

## Goals / Non-Goals

**Goals:**

- One behaviour for both modes.
- Native cancellation.

**Non-Goals:**

- Reactive types.
- Page streams, authentication flows, the send queue and the sync loop, covered by other changes.

## Decisions

### Separate asynchronous interfaces reached from `MatrixClient.async()`

Existing interfaces stay unchanged and names stay identical. Alternative: `xxxAsync` methods next to each blocking one, rejected because it doubles every interface and needs default methods for compatibility.

### Built on `executeAsync`

Cancellation and non-blocking I/O come from the transports. Alternative: run the blocking call on a virtual thread, much smaller, but cancellation would depend on how each transport handles interruption. Worth a second look during review.

### Requests are prepared on a virtual thread

Preparing a request may block: first login, account lookup of an application service, server versions of a virtual user. The asynchronous form runs the preparation on a virtual thread, then sends the request with `executeAsync`, so the caller never waits and the preparation code is the same in both forms. No executor is configurable, so the SDK has none to close. Alternative: make every preparation step asynchronous, rejected because it doubles that code and changes the `MatrixAuthentication` SPI.

### Shared work is not cancelled

Cancelling a future cancels the request in flight of that operation, including a room version lookup made for it. A first login, a token refresh and a server versions read are shared between requests, so cancelling one operation does not cancel them; the request of the cancelled operation is then not sent.

### Blocking form stays independent

It keeps calling the blocking methods of the transport (`get`, `post`…), so its behaviour does not change, including for a transport which overrides them.

### Compatibility

- Breaks existing code: No: only new types and methods.
- Breaks serialization: No.
- Breaks binary compatibility: No: new default methods keep existing implementers linking.
- Could be an extension: An extension module could wrap calls on an executor, without native cancellation.

## Risks / Trade-offs

- [Two surfaces drift apart] → a test compares them.
- [Very large change] → delivered interface by interface.
