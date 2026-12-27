# Design

## Context

`sendMessage` and `sendRedaction` call [`PUT /_matrix/client/v3/rooms/{roomId}/send/{eventType}/{txnId}`](https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3roomsroomidsendeventtypetxnid). `RoomManagementImpl` already serializes any `EventContent` in canonical JSON and handles `UnknownEventContent` by writing its raw map.

## Goals / Non-Goals

**Goals:**

- One method covering every non-state event content.

**Non-Goals:**

- Making `RoomMessage`, `Encrypted` or `VerificationStart` extensible.
- An asynchronous variant, which the other send operations do not have either.
- Room version checks, handled by `enforce-room-version-features`.

## Decisions

- **Name `sendEvent`, parameters as `sendMessage`.** A raw `(String type, Map content)` overload is not added: `UnknownEventContent` already expresses it.
- **Reject `StateEventContent` with `IllegalArgumentException`.** Sending it would create a timeline event with a state type that changes no state.
- **Abstract interface method**, not a `default` that throws: the interface is meant to be implemented by the SDK only, and nothing is released.
- **Keep `sendMessage` and `sendRedaction`** unchanged.

## Compatibility

1. Breaks existing code: only third-party implementations of `RoomManagement`, such as hand-written test doubles.
2. Breaks serialization: no.
3. Breaks binary compatibility: adding a method keeps existing callers linked; a third-party implementation would throw `AbstractMethodError` if the method were called.
4. Possible through an extension: no, the client exposes no generic request.

## Risks / Trade-offs

- [Contents with non-integer numbers are refused by canonical JSON] → Same rule as other events; state it in the Javadoc.
- [A content may report a state type without implementing `StateEventContent`: a custom content, or an `UnknownEventContent` such as a state content the SDK could not map] → Not rejected, only `StateEventContent` is; the Javadoc says that both are sent as timeline events that change no state, and directs state types to `sendState`.
