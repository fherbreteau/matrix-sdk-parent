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

### Failed reads are not cached

The client uses the versions of the application service and the next need reads them again, so that a transient failure, or a user registered later, does not keep the fallback. The cost is one request and one warning per need while the read keeps failing, and two per authenticated media call, which consults the versions twice. Alternative: cache the fallback, rejected as it would last until eviction.

### Bounded cache keyed by user

An application service can have many users.

## Risks / Trade-offs

- [A server may ignore the `user_id`] → then nothing differs from today; test 5 tells before implementation.
