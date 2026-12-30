# Design

## Context

`Synchronizer` offers `syncImmediate` and a `CompletableFuture` `sync` with a timeout. `sync-async-endpoints.md` asks for token advancement, backoff, shutdown and publication to be decided. See [`GET /sync`](https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync).

## Goals / Non-Goals

**Goals:**

- Usable from a bot with a few lines.
- No event lost when processing fails.

**Non-Goals:**

- Local room state (`room-state-management.md`).
- Persisting tokens: the application stores them.

## Decisions

### Listener, not `Flow.Publisher`

A sequential callback gives natural backpressure and a clear acknowledgement point. A `Flow` adapter can be added on top later.

### At-least-once delivery

`since` advances only after the listener returns. Alternative: advance on receipt, rejected because a crash would lose events.

### The loop owns one virtual thread

No executor to configure. Alternative: an application executor, can be added as an option later.

### Compatibility

- Breaks existing code: No: only new types and methods.
- Breaks serialization: No.
- Breaks binary compatibility: No: new default methods keep existing implementers linking.
- Could be an extension: Yes, outside the SDK on the single-call API, but the SDK constraints require it in the SDK.

## Risks / Trade-offs

- [A listener that always fails replays the same batch] → increasing delay and an error callback that can stop the loop.
- [Duplicate delivery after a failure] → documented; event IDs let applications deduplicate.
