# Design

## Context

`RateLimitMatrixException` and `ErrorHandler` already compute the delay. `RefreshOnUnauthorizedTransport` shows the decorator pattern. See [rate limiting](https://spec.matrix.org/v1.19/client-server-api/#rate-limiting).

## Goals / Non-Goals

**Goals:**

- One policy for every endpoint.
- No behaviour change by default.

**Non-Goals:**

- Retrying 5xx answers or communication failures, which is not safe for non-idempotent requests.
- Client-side throttling.

## Decisions

### Opt-in

A silent retry would block callers for an unbounded time and change today's behaviour. Alternative: on by default, rejected.

### Transport decorator in `internal`

It covers every endpoint without touching the management implementations. Alternative: retry in each `XxxManagementImpl`, rejected as duplication.

### 429 only

A rate-limited request was not processed, so sending it again is safe for every method.

### Direct calls only

The sync loop and the send queue always resend after 429, with or without a policy. Their requests bypass the retry decorator, so that two layers never retry the same request. They reuse the delay computation.

### Compatibility

- Breaks existing code: No: only new types and methods.
- Breaks serialization: No.
- Breaks binary compatibility: No: new default methods keep existing implementers linking.
- Could be an extension: No: retry must sit inside the client's transport chain. An application can wrap a `Transport`, but cannot retry one-shot bodies or see bounds shared with the SDK.

## Risks / Trade-offs

- [Blocking callers wait on their thread] → delays are bounded and virtual threads are the intended model.
