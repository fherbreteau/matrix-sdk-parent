# Design

## Context

`Transport.executeStreaming` exists for the three providers; `IdentityTransport`, `LoginAwareTransport` and `RefreshOnUnauthorizedTransport` inherit the default that refuses it. See [content repository](https://spec.matrix.org/v1.19/client-server-api/#content-repository).

## Goals / Non-Goals

**Goals:**

- Bounded memory.

**Non-Goals:**

- Encrypted attachment handling.
- Changing the existing buffered methods.

## Decisions

### New methods with a closeable result

The buffered methods return `transport.Response`; changing them would break callers.

### Errors are read and mapped before returning

The caller only ever receives a successful body.

### `timeout_ms` as an optional argument of the new methods only

No new overload of the buffered ones.

### Compatibility

- Breaks existing code: No: only new types and methods.
- Breaks serialization: No.
- Breaks binary compatibility: No: new default methods keep existing implementers linking.
- Could be an extension: No: decorators are internal, so only the SDK can stream with its authentication.

## Risks / Trade-offs

- [Caller forgets to close] → `AutoCloseable` result, documented with try-with-resources.
