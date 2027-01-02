# Design

## Context

Operations take an optional `AuthenticationData` or a request holding it. See [User-Interactive Authentication](https://spec.matrix.org/v1.19/client-server-api/#user-interactive-authentication-api).

## Goals / Non-Goals

**Goals:**

- Works with existing operations, without new overloads.

**Non-Goals:**

- Solving stages for the user (captcha, terms, email).
- OAuth 2.0 servers, which do not use this API.

## Decisions

### The flow wraps a function of `AuthenticationData`

One type covers every operation. Alternative: a flow-returning variant per operation, rejected as much more surface.

### Blocking

Consistent with the management API; the asynchronous view can wrap it later.

### Compatibility

- Breaks existing code: No: only new types and methods.
- Breaks serialization: No.
- Breaks binary compatibility: No.
- Could be an extension: Yes, an application can loop on the exception; the flow removes the session handling.

## Risks / Trade-offs

- [The function ignores its argument and loops] → the flow detects a repeated 401 with no progress and reports the server error.
