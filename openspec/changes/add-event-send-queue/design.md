# Design

## Context

`PUT .../send/{eventType}/{txnId}` is idempotent per access token. See [transaction identifiers](https://spec.matrix.org/v1.19/client-server-api/#transaction-identifiers).

## Goals / Non-Goals

**Goals:**

- No duplicate and no reordering within a room.

**Non-Goals:**

- Persistence across restarts.
- Local echo.
- State events.

## Decisions

### In memory

Persistence needs a storage abstraction; applications needing it keep their own queue.

### One virtual thread per room with pending events

Simple ordering without a shared scheduler.

### Bounded queue that rejects when full

Avoids unbounded memory.

### Compatibility

- Breaks existing code: No: only new types and methods.
- Breaks serialization: No.
- Breaks binary compatibility: No.
- Could be an extension: Yes, on the public send operations; it is offered in core as the documented recommendation.

## Risks / Trade-offs

- [A token refresh or new login changes the transaction scope] → documented: a resend after a new login can duplicate.
