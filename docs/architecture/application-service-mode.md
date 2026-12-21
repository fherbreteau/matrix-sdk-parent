# Application service mode

Design proposal for using the SDK as the Client-Server client of an application service (AS).

Status: **accepted**, not implemented. See [Decisions](#decisions) and [Follow-up](#follow-up).

Sources: [Application Service API v1.19 — Client-Server API Extensions](https://spec.matrix.org/v1.19/application-service-api/#client-server-api-extensions), [Client-Server API v1.19](https://spec.matrix.org/v1.19/client-server-api/), OpenAPI definitions `data/api/client-server/appservice_*.yaml` of the `v1.19` tag of [`matrix-org/matrix-spec`](https://github.com/matrix-org/matrix-spec).

## Scope

The first consumer of the SDK is a bot built as an application service, in a separate project. It has two sides:

| Side | Direction | Owner |
|---|---|---|
| Application Service API (`PUT /_matrix/app/v1/transactions/{txnId}`, `/users/{userId}`, `/rooms/{roomAlias}`, `/ping`, `/thirdparty/...`) | homeserver → AS | **The bot project.** Permanently out of scope for this SDK (see [Decisions](#decisions)). |
| Client-Server API with the AS extensions | AS → homeserver | **This SDK.** Subject of this document. |

The bot drives **several virtual users at the same time**: one transaction may contain events for many users, and the bot reacts on behalf of each of them, possibly from concurrent virtual threads.

## What the specification requires from the client

| Feature | Rule | Spec |
|---|---|---|
| Authentication | The `as_token` is sent as the access token, preferably in `Authorization: Bearer`. | [Identity assertion](https://spec.matrix.org/v1.19/application-service-api/#identity-assertion) |
| Acting as a virtual user | `user_id` query parameter, on any request except account management. Without it, the request acts as the `sender_localpart` user. The user must be in one of the AS user namespaces. | [Identity assertion](https://spec.matrix.org/v1.19/application-service-api/#identity-assertion) |
| Acting as a device (v1.17) | `device_id` query parameter. Unknown device → 400 `M_UNKNOWN_DEVICE`. Without it, operations that need a device (e.g. uploading one-time keys) fail. | [Identity assertion](https://spec.matrix.org/v1.19/application-service-api/#identity-assertion) |
| Timestamp massaging (v1.3) | `ts` query parameter, **only** on `PUT /rooms/{roomId}/send/{eventType}/{txnId}` and `PUT /rooms/{roomId}/state/{eventType}/{stateKey}`. | [Timestamp massaging](https://spec.matrix.org/v1.19/application-service-api/#timestamp-massaging) |
| Creating users | `POST /register` with `"type": "m.login.application_service"` and the `as_token`. `"inhibit_login": true` is mandatory on servers without the legacy authentication API (otherwise 400 `M_APPSERVICE_LOGIN_UNSUPPORTED`). Outside the namespaces: `M_EXCLUSIVE`. | [Server admin style permissions](https://spec.matrix.org/v1.19/application-service-api/#server-admin-style-permissions) |
| Logging in as a user (v1.2) | `POST /login` with `m.login.application_service`. Forbidden on servers without the legacy authentication API. | [Server admin style permissions](https://spec.matrix.org/v1.19/application-service-api/#server-admin-style-permissions) |
| `/sync` | **Must** be called with a virtual user (`user_id` present). The AS is expected to rely on transactions rather than syncing as the `sender_localpart` user. | [Using /sync and /events](https://spec.matrix.org/v1.19/application-service-api/#using-sync-and-events) |
| Ping (v1.7) | `POST /_matrix/client/v1/appservice/{appserviceId}/ping`, optional `transaction_id`, returns `duration_ms`. | [Pinging](https://spec.matrix.org/v1.19/application-service-api/#post_matrixclientv1appserviceappserviceidping) |
| AS room directories | `PUT /_matrix/client/v3/directory/list/appservice/{networkId}/{roomId}` with `visibility`. | [Published room directories](https://spec.matrix.org/v1.19/application-service-api/#published-room-directories) |
| Devices and cross-signing (v1.17) | `PUT /devices/{deviceId}` creates a device. `DELETE /devices/{deviceId}`, `POST /delete_devices` and `POST /keys/device_signing/upload` do not require User-Interactive Authentication for an AS. | [Device management](https://spec.matrix.org/v1.19/application-service-api/#device-management), [Cross-signing](https://spec.matrix.org/v1.19/application-service-api/#cross-signing) |

## Requirements for the design

1. **Concurrency**: several virtual users act at the same time, from different threads, without interfering.
2. **Shared infrastructure**: one HTTP transport, one connection pool, one JSON codec, one discovery for the whole AS, regardless of the number of virtual users.
3. **Same API as a regular client**: sending a message as a virtual user uses the same `MatrixClient` / `RoomManagement` methods as a regular user. No parallel AS-specific copy of the API.
4. **Compatible with the asynchronous mode**: the identity must survive executor hops of a `CompletableFuture`.
5. **No impersonation on an existing client**: a client never changes identity and never produces another identity from itself (no `client.asUser(userId)`).
6. **No I/O when obtaining a client** for a virtual user: a bot may handle thousands of users.

## Proposed design

### Principle: identity is fixed at creation, infrastructure is shared

The design separates what is shared from what identifies the caller:

- **Connection context** (shared, immutable): resolved base URI, `JsonCodec`, `HttpTransport`, authentication, retry policy. Built once, with discovery done once.
- **Identity** (per client, immutable): who the requests act as. For a regular client, it is implied by its access token. For an AS client, it is an optional `user_id` and an optional `device_id`.

A `MatrixClient` is the pair *(context, identity)*. Its identity is given when it is created and never changes. The application service is **not** a `MatrixClient`: it is the object that owns the shared context and hands out clients.

### Public API

New package `io.github.fherbreteau.matrix_client.core.appservice`:

```java
ApplicationService appService = MatrixClientFactory.factory("https://matrix.example.org")
        .discover(true)
        .applicationService(asToken);          // terminal method, like build()

// Operations of the AS itself, authenticated with the as_token only
UserId alice = appService.registerUser("_irc_alice");   // POST /register, m.login.application_service, inhibit_login=true
PingResult ping = appService.ping("irc-bridge", null);  // POST /_matrix/client/v1/appservice/{appserviceId}/ping
appService.publishRoom("irc", roomId, Visibility.PUBLIC); // PUT /directory/list/appservice/{networkId}/{roomId}

// Clients, one per identity
MatrixClient sender = appService.senderClient();                    // no user_id: acts as sender_localpart
MatrixClient aliceClient = appService.client(alice);                // ?user_id=@_irc_alice:example.org
MatrixClient aliceDevice = appService.client(alice, DeviceId.of("ABC123")); // ?user_id=...&device_id=ABC123
```

Concurrent use by the bot, one virtual thread per incoming event:

```java
try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
    for (ClientEvent event : transaction.events()) {
        executor.submit(() -> appService.client(puppetOf(event.sender()))
                .getRoomById(event.roomId())
                .sendMessage(...));
    }
}
```

Properties:

| Property | Guarantee |
|---|---|
| `ApplicationService` | Immutable, thread-safe, long-lived. One per AS registration. |
| `appService.client(...)` | No I/O. Returns a lightweight immutable object (two references). Calling it twice for the same identity returns equivalent clients; the bot may cache them or not. |
| AS `MatrixClient` | Implements the same `MatrixClient` interface as a regular client. Thread-safe. Its identity never changes. |
| Regular `MatrixClientFactory.build()` | Unchanged. |

### How this differs from `asUser`

The rejected shape was `MatrixClient other = client.asUser(userId)`. The proposed shape differs on three points:

| | `client.asUser(userId)` | `appService.client(userId)` |
|---|---|---|
| Who creates the identity | An existing client derives another identity from itself. | The owner of the shared context creates a client for a given identity. |
| Impact on `MatrixClient` | Gains a method that is meaningless (or must throw) for a regular user. | Unchanged. AS-specific operations live on `ApplicationService` only. |
| Ambiguity | `client.asUser(a).asUser(b)`, identity of the "parent" client, chaining with `device_id`. | None: a client has exactly one identity, decided once. |

If the issue with `asUser` was having one object per virtual user at all, see the rejected alternatives B and C: they avoid it, at a cost described there.

### Internal structure

```
MatrixClientFactory ──applicationService(asToken)──▶ ApplicationService
        │ build()                                         │ senderClient() / client(userId[, deviceId])
        ▼                                                 ▼
  MatrixClientImpl(context, RequestIdentity.NONE)   MatrixClientImpl(context, RequestIdentity.of(userId, deviceId))
                      │                                   │
                      └──────────────┬────────────────────┘
                                     ▼
                     internal.RequestFactory (shared, in the context)
                       path + query parameters
                       + identity parameters (user_id, device_id)
                       + authentication headers (MatrixAuthentication)
                                     ▼
                               HttpTransport
```

- `internal.MatrixContext`: shared immutable state. Built once by `MatrixClientFactory`, including discovery. It also holds the event type registry and the `EventMapper`, shared by every virtual user ([event-content-typing.md](event-content-typing.md#access-to-the-mapper-and-caching)).
- `internal.RequestIdentity`: `NONE`, or `(UserId, DeviceId)` with an optional device. Its only job is to append `user_id` and `device_id` to the query string.
- `internal.RequestFactory`: the only place that builds an `HttpRequest`. Every endpoint method gives it a path and query parameters; it adds the identity and the authentication headers.
- `MatrixAuthentication` keeps its role: **authentication only**. The AS uses a fixed-token authentication with the `as_token`. Identity assertion is not authentication and does not go through this SPI, which therefore does not change.

### Endpoint-specific rules

| Case | Behaviour | Status |
|---|---|---|
| `ts` on `send` / `state` | Exposed as an optional `Instant` on the send and state methods of `RoomManagement` (not written yet). A non-AS client given a timestamp throws `IllegalStateException` before any request. Converted to milliseconds since the epoch. | Certain for the spec rule. The fail-fast choice is a proposal. |
| `ts` on other endpoints | Not exposed. The spec forbids it (e.g. `/kick`). | Certain. |
| `/sync` on `senderClient()` | `syncClient()` throws `IllegalStateException`: the spec requires a `user_id`. | Certain for the spec rule. |
| Account management on an AS client (password change, deactivation, 3PID) | The spec says identity assertion does not apply. The corresponding `UserManagement` methods throw `UnsupportedOperationException` on AS clients. | Decided for the first version. **Assumed**: the spec does not list which endpoints form "account management"; the behaviour must be checked against a reference homeserver before the final version (see [Follow-up](#follow-up)). |
| Device deletion and cross-signing upload | AS clients send them without an `auth` object; the server must not ask for UIA. If it still answers 401 with flows, the SDK surfaces it as usual (`AdditionalAuthenticationRequiredMatrixException`). | Certain for the spec rule. |
| New error codes | `M_EXCLUSIVE`, `M_UNKNOWN_DEVICE`, `M_APPSERVICE_LOGIN_UNSUPPORTED` are carried by `MatrixException#code`. No new exception type needed. | Proposal. |
| `POST /login` with `m.login.application_service` | Not in the first version. Since v1.17, `device_id` masquerading covers the need for per-user devices without per-user access tokens, and this login type is not available on OAuth-only servers. | Decided: deferred, **must be added later** (see [Follow-up](#follow-up)). |

### Thread safety

- `ApplicationService`, `MatrixContext`, `RequestIdentity` and AS clients are immutable.
- The `EventMapper` is shared by all virtual users; it is stateless (no cache), immutable and thread-safe.
- `HttpTransport` and `JsonCodec` are shared by all virtual users. Their SPI Javadoc must state that implementations **must be thread-safe**. This is not documented today.
- The fixed `as_token` needs no refresh, so the AS mode is not affected by the refresh race described in [sync-async-endpoints.md § 4](sync-async-endpoints.md).

### Asynchronous mode

The identity is a field of the client object, not a property of the current thread. A `CompletableFuture` variant of any method keeps the identity whatever executor runs it. This is the main reason to reject implicit contexts (alternative C).

### Rate limiting

Application services are usually registered with `rate_limited: false`, but the SDK must not assume it: the 429 handling and retry policy of the regular mode apply unchanged. The policy lives in the shared context, so all virtual users of one AS share it.

## Rejected alternatives

### A. `client.asUser(userId)`

Rejected by the project owner. See [How this differs from `asUser`](#how-this-differs-from-asuser).

### B. Identity as a parameter of every method

```java
client.getRoomById(roomId).sendMessage(as(alice), content);
```

- Every method of `MatrixClient`, `RoomManagement`, `UserManagement`, `Synchronizer` gets an extra parameter, meaningless for regular users.
- Doubles the API surface, or pollutes the regular-user API.

### C. Implicit context (`ThreadLocal` or `ScopedValue`)

```java
ScopedValue.where(ACTING_AS, alice).run(() -> client.getRoomById(roomId).sendMessage(content));
```

- The identity is invisible in the code that sends the request.
- `ThreadLocal`: lost on any executor hop, so incompatible with the `CompletableFuture` variant. Leaks with thread pools.
- `ScopedValue`: preview feature in Java 21 (final only in JDK 25). The project targets Java 21 without preview features.

### D. `HttpTransport` decorator added by the bot

The bot wraps the transport and appends `user_id` to every URI. It needs no SDK change, but:

- the transport does not know the endpoint, so it cannot apply the `ts` and `/sync` rules;
- the identity has to come from a `ThreadLocal` (same issues as C);
- it parses and rebuilds URIs, so it is fragile.

### E. Query parameters in the `MatrixAuthentication` SPI

Extending `MatrixAuthentication` so that it returns query parameters as well as headers. It works, but it conflates authentication (who signs the request) with identity assertion (who the request acts as), and changes a public SPI for a concern that the internal request layer can handle alone.

## Compatibility

The project is at `1.0.0-SNAPSHOT` and has never been released, so no existing code depends on it. The answers below describe the effect on the API as it stands today.

| Question | Answer |
|---|---|
| 1. Does it break existing code? | No. New types (`ApplicationService`, `PingResult`) and a new terminal method `MatrixClientFactory#applicationService(String)`. `MatrixClient`, `MatrixAuthentication` and `HttpTransport` are unchanged. The constructor of `internal.MatrixClientImpl` changes, but it is not public API. |
| 2. Does it break serialization? | No. New request and response bodies only (`m.login.application_service` registration, ping, AS room directory). Existing model records are unchanged. |
| 3. Does it break binary compatibility? | No. Additions only on public types. |
| 4. Could it be done through an extension? | Partly, through a transport decorator (alternative D), but not correctly: the `ts` and `/sync` rules need to know the endpoint, and the identity would have to travel through a `ThreadLocal`. The design belongs in `matrix-core`. |

## Prerequisites found in the current code

These problems block the AS mode or affect it directly. They were found while writing this document and are reported here, not fixed.

| Location | Problem | Certainty |
|---|---|---|
| [`FixedTokenMatrixAuthentication.java:7`](../../matrix-core/src/main/java/io/github/fherbreteau/matrix_client/core/auth/FixedTokenMatrixAuthentication.java), [`SessionHolder.java:11`](../../matrix-core/src/main/java/io/github/fherbreteau/matrix_client/core/auth/SessionHolder.java) | The header is named `Authentication`. The spec requires `Authorization: Bearer <token>` ([Using access tokens](https://spec.matrix.org/v1.19/client-server-api/#using-access-tokens)). Every authenticated request, AS ones included, is rejected with 401 `M_MISSING_TOKEN`. | Certain |
| [`MatrixClientImpl.java:56`](../../matrix-core/src/main/java/io/github/fherbreteau/matrix_client/core/internal/MatrixClientImpl.java) | The authentication is created with the constructor parameter `baseUri` (the URL before discovery), not with the resolved `this.baseUri`. With `discover(true)`, `/login` and `/refresh` are sent to the well-known host instead of the homeserver. | Certain |
| [`MatrixClientImpl.java:55`](../../matrix-core/src/main/java/io/github/fherbreteau/matrix_client/core/internal/MatrixClientImpl.java) | Discovery (a network call) runs in the client constructor. Creating one client per virtual user would repeat it each time. It must move to the shared context (requirement 6). | Certain |
| `HttpTransport`, `JsonCodec` | No documented thread-safety contract, while the AS mode shares them between all virtual users. | Certain |

## Decisions

1. **Names**: `ApplicationService`, `senderClient()`, `client(UserId)`, `client(UserId, DeviceId)`, `MatrixClientFactory#applicationService(String)` are accepted.
2. **Account management**: blocked in the SDK on AS clients (`UnsupportedOperationException`) for the first version. To be revisited after testing against a reference homeserver.
3. **Namespace check**: no local check. The SDK relies on the server error (`M_EXCLUSIVE` / `M_FORBIDDEN`) and does not take the registration namespace patterns.
4. **AS login** (`POST /login` with `m.login.application_service`): out of the first version, but required before the final version.
5. **Homeserver → AS side**: never handled by the SDK, in any module. The SDK is limited to client → homeserver communication, whether the client is an application service or a regular user. The Application Service API endpoints (transactions, user and room alias queries, ping, third-party lookups) are implemented by each application service project.

## Follow-up

Work deferred by the decisions above. **Each item must be done before the final version.**

| Item | What to do |
|---|---|
| Account management on AS clients | Run the account management endpoints (password change, deactivation, 3PID operations) with an `as_token` and a `user_id` against a reference homeserver. Keep the SDK block, or replace it with the observed server behaviour, and update the [Endpoint-specific rules](#endpoint-specific-rules). |
| AS login | Add `POST /login` with `m.login.application_service` to `ApplicationService` ([spec](https://spec.matrix.org/v1.19/application-service-api/#server-admin-style-permissions)). It returns a regular `MatrixClient` with its own access token. On servers without the legacy authentication API, the server answers 400 `M_APPSERVICE_LOGIN_UNSUPPORTED`. |
| Versions of a virtual user | Decide how `client(UserId)` reads the versions of its user: `/versions` with identity assertion, or a login first. Deferred until tested against a reference homeserver ([server-version-compatibility.md](server-version-compatibility.md#2-version-detection-after-discovery-and-after-each-login), test 5). |