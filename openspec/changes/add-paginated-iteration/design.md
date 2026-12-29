# Design

## Context

Token names differ: `from`/`end`, `from`/`next_batch`, `since`/`next_batch`, `from`/`next_token`, and `next_batch` for search.

## Goals / Non-Goals

**Goals:**

- One behaviour for every paginated endpoint.

**Non-Goals:**

- Caching pages.
- `/context`, whose tokens feed `/messages`.

## Decisions

### `Stream` of responses, not of items

Responses carry more than one list (state, users, counts). Applications can `flatMap`.

### Sequential stream

Pages depend on each other.

### Compatibility

- Breaks existing code: No: only new types and methods.
- Breaks serialization: No.
- Breaks binary compatibility: No: new default methods keep existing implementers linking.
- Could be an extension: Yes, applications can write it; offering it avoids repeating the token rules.

## Risks / Trade-offs

- [An unfiltered stream can read a very long history] → documented; `limit` and `takeWhile` stop requests.
