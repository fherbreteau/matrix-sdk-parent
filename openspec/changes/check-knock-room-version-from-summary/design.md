# Design

## Context

See [room summary](https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1room_summaryroomidoralias) (v1.15) and `room-version-features.md`, which set it aside for now.

## Goals / Non-Goals

**Goals:**

- Make the knock check effective.

**Non-Goals:**

- Checking `initial_state` or other raw contents, excluded by decision 8.

## Decisions

### Summary only as a fallback

A cached or readable version costs no request.

### Failures are not errors

The check is a convenience; the server stays the authority.

## Risks / Trade-offs

- [Extra request on servers without the endpoint] → one failed call per knock, then the knock proceeds.
