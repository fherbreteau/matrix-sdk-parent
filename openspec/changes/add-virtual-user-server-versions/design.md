# Design

## Context

`MatrixContext` holds one set of versions. `client(userId)` must stay free of network I/O.

## Goals / Non-Goals

**Goals:**

- Per-user `unstable_features`.

**Non-Goals:**

- Logging each user in to read versions.

## Decisions

### Identity assertion on `/versions`, read lazily

One request and no new session. Alternative: log the user in (`add-appservice-login`), rejected as it creates a device per virtual user.

### Bounded cache keyed by user

An application service can have many users.

## Risks / Trade-offs

- [A server may ignore the `user_id`] → then nothing differs from today; test 5 tells before implementation.
