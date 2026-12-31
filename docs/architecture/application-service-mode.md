# Application service mode

Design for using the SDK as the Client-Server client of an application service (AS).

Status: **accepted**, implemented. See [Decisions](#decisions).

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

## Design

### Principle: identity is fixed at creation, infrastructure is shared

The design separates what is shared from what identifies the caller:

- **Connection context** (shared, immutable): resolved base URI, `JsonCodec`, `Transport`, authentication, server versions of the application service (virtual users read their own on first need). Built once, with discovery done once.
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
Duration ping = appService.ping("irc-bridge", null);    // POST /_matrix/client/v1/appservice/{appserviceId}/ping
appService.publishRoom("irc", roomId, Visibility.PUBLIC); // PUT /directory/list/appservice/{networkId}/{roomId}

// A session of its own for a user: POST /login, m.login.application_service
MatrixClient aliceSession = appService.login(alice, DeviceId.of("BRIDGE"), "Bridge");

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

The `ApplicationService` is `AutoCloseable`: closing it closes a transport loaded by the factory. Closing one of its clients does nothing ([transport resource lifecycle](transport-resource-lifecycle.md)).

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
  MatrixClientImpl(context, REGULAR)               MatrixClientImpl(context, virtual user)
                      │                                   │
                      └──────────────┬────────────────────┘
                                     ▼
                     internal.IdentityTransport (one per identity)
                       + user_id, device_id on authenticated requests
                                     ▼
                          shared Transport
```

- `internal.MatrixContext`: shared immutable state, built once, including discovery and the server versions. A virtual user client sees a copy of it with the versions of its user, kept by `internal.VirtualUserVersions`. It also holds the `EventMapper` and the room version cache ([room version features](room-version-features.md)).
- `internal.RequestIdentity`: who a client acts as: regular client, AS sender, or virtual user with an optional device.
- `internal.IdentityTransport`: the only place which adds `user_id` and `device_id`. It wraps the shared transport inside the SDK and leaves requests without `Authorization` header, such as discovery, unchanged. Unlike the rejected [alternative D](#d-transport-decorator-added-by-the-bot), the identity is a field, and the endpoint rules are applied by the SDK above it.
- `MatrixAuthentication` keeps its role: **authentication only**. AS clients use a fixed authentication with the `as_token`. Identity assertion is not authentication and does not go through this SPI, which does not change.
- The user ID of the sender is not given to the SDK. The operations which need it (account data, filters, push rules of the sender) read it once with `GET /account/whoami`.

### Endpoint-specific rules

| Case | Behaviour |
|---|---|
| `ts` on `send` / `state` | Optional `Instant` on `sendMessage`, `sendEvent`, `sendRedaction` and `sendState` of `RoomManagement`, sent as milliseconds since the epoch. A regular client given a timestamp throws `IllegalStateException` before any request. |
| `ts` on other endpoints | Not exposed. The spec forbids it (e.g. `/kick`). |
| `/sync` on `senderClient()` | `syncClient()` throws `IllegalStateException`: the spec requires a `user_id`. |
| Account management on an AS client | The spec says identity assertion does not apply. `UserManagement#changePassword`, `resetPasswordForEmail`, `resetPasswordForMsisdn`, `deactivateAccount`, and every `AccountManagement` method on third-party identifiers throw `UnsupportedOperationException` without sending a request. The spec does not list which endpoints form "account management": this list is a choice of the SDK. See [observed behaviour](#observed-behaviour-of-synapse). |
| Mutual rooms (`getMutualRooms`) | `GET /mutual_rooms` already uses `user_id` for the other user, so it cannot also carry the asserted identity. Every AS client, sender included, throws `UnsupportedOperationException` without sending a request. |
| Registering a user | `registerUser` sends `type`, `username` and `inhibit_login: true` only: the codecs write unset record components as `null`, which Synapse rejects for this endpoint. |
| Device deletion and cross-signing upload | AS clients send them without authentication data; the server must not ask for UIA. If it still answers 401 with flows, the SDK surfaces it as usual (`AdditionalAuthenticationRequiredMatrixException`). |
| New error codes | `M_EXCLUSIVE`, `M_UNKNOWN_DEVICE`, `M_APPSERVICE_LOGIN_UNSUPPORTED` are carried by `MatrixException#getCode`. No new exception type. |
| Server versions | Read once, authenticated with the `as_token`, when the `ApplicationService` is created. A virtual user client reads its own on first need (see [Versions of a virtual user](#versions-of-a-virtual-user)). `client(userId, deviceId)` logs a warning when the server does not advertise v1.17. |
| `POST /login` with `m.login.application_service` | `login` returns a regular client (see [Logging a user in](#logging-a-user-in)). |

### Logging a user in

`ApplicationService#login(userId, deviceId, initialDeviceDisplayName)` sends `POST /login` with the `as_token` at once, and returns a client which behaves as after a password login: it uses the issued access token, sends no `user_id`, and has none of the restrictions of identity assertion. It cannot set event timestamps, which need the `as_token`.

- The login asks for a refresh token.
- The server versions are read again with the new token, for this client only. It shares the discovery, codec, transport and room version cache of the application service.
- The application owns the session and can log it out. As with a password login, a request sent after a logout logs in again. The SDK does not cache the returned clients.
- Closing the client closes nothing, and does not stop the retries of the application service.

### Versions of a virtual user

`unstable_features` may differ per user, so a virtual user client uses the versions read with that user's identity: `GET /versions` with the `as_token` and the `user_id`, without `device_id`. No user is logged in, so no device is created ([test 5](server-version-compatibility.md#removing-unsupported-parameters-instead-of-refusing)).

- They are read on first need, never by `client(userId)`: by the first operation which depends on them, or by `serverVersions()`, which may therefore block.
- They are kept by user ID in the `ApplicationService`, for the 10,000 most recently used users. Concurrent needs of one user share one request. They are not read again, unlike those of a session after a login.
- When they cannot be read, the client uses the versions of the application service and logs a `WARNING`. The failure is not kept: the next need reads them again. This happens with a user which is not registered yet, refused by Synapse from v1.134.0.
- `client(userId, deviceId)` still checks `device_id` against the versions of the application service, since it sends no request.

### Observed behaviour of Synapse

Recorded with `matrixdotorg/synapse:v1.164.1` by `ApplicationServiceSynapseIntegrationTest` (`-Psynapse-integration`), with an `as_token` and the `user_id` of a virtual user:

| Request | Result |
|---|---|
| `GET /account/3pid` | 200 |
| `POST /account/password` | 500 `M_UNKNOWN` |
| `POST /account/deactivate` | 200, and **the virtual user is deactivated** |
| Unknown `device_id` | 400 `M_UNKNOWN_DEVICE` |
| `PUT /devices/{deviceId}`, then `DELETE` through the SDK | Device created, then deleted without UIA |
| `send` with `ts` | The event has that `origin_server_ts` |
| `GET /mutual_rooms` with the other user and an asserted `user_id` | 400 `M_INVALID_PARAM`, duplicate parameter |
| `GET /mutual_rooms` of the sender, naming another user | The server acts as **that user** |
| `ping` with a registration without `url` | `M_URL_NOT_SET` |
| `login` of a virtual user with a device ID, then `/sync` and `logout` | The session has that device; the application service still acts as the user after the logout |
| `GET /versions` for a virtual user with an experimental feature enabled | The answer has the flag of that user, not the one of the sender |

Synapse does not refuse account management with identity assertion, so the SDK block is the only protection. It is kept: the specification excludes these endpoints from identity assertion.

Not tested: cross-signing upload, a successful ping, `device_id` against a server older than v1.17, and `POST /logout` on an AS client (not blocked; its effect with an `as_token` is unknown).

### Thread safety

- `ApplicationService`, `MatrixContext`, `RequestIdentity` and AS clients are immutable, apart from the room version cache (synchronized), the versions of the virtual users (synchronized, with no lock held during a request) and the user ID of the sender, read on first use.
- The `EventMapper` is shared by all virtual users; it is stateless (no cache), immutable and thread-safe.
- `Transport` and `JsonCodec` are shared by all virtual users. Their SPI Javadoc states that implementations **must be thread-safe**.
- The fixed `as_token` needs no refresh, so the AS mode is not affected by the refresh race described in [sync-async-endpoints.md § 4](sync-async-endpoints.md).

### Asynchronous mode

The identity is a field of the client object, not a property of the current thread. A `CompletableFuture` variant of any method keeps the identity whatever executor runs it. This is the main reason to reject implicit contexts (alternative C).

### Rate limiting

Application services are usually registered with `rate_limited: false`, but the SDK must not assume it. A 429 is reported as `RateLimitMatrixException` unless a retry policy is configured with `MatrixClientFactory#retryPolicy`, which then applies to every client of the application service.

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

### D. `Transport` decorator added by the bot

The bot wraps the transport and appends `user_id` to every URI. It needs no SDK change, but:

- the transport does not know the endpoint, so it cannot apply the `ts` and `/sync` rules;
- the identity has to come from a `ThreadLocal` (same issues as C);
- it parses and rebuilds URIs, so it is fragile.

### E. Query parameters in the `MatrixAuthentication` SPI

Extending `MatrixAuthentication` so that it returns query parameters as well as headers. It works, but it conflates authentication (who signs the request) with identity assertion (who the request acts as), and changes a public SPI for a concern that the internal request layer can handle alone.

## Compatibility

The project is at `1.0.0-SNAPSHOT` and has never been released.

| Question | Answer |
|---|---|
| 1. Does it break existing code? | Only external implementations of `RoomManagement`, which must implement the four new timestamp methods, and of `ApplicationService`, which must implement `login`. `MatrixClient`, `MatrixAuthentication` and `Transport` signatures are unchanged; `JsonCodec` and `Transport` implementations must now be thread-safe. |
| 2. Does it break serialization? | No. Existing model records are unchanged. |
| 3. Does it break binary compatibility? | No for callers: additions only on public types. An external `RoomManagement` compiled before has no timestamp methods. |
| 4. Could it be done through an extension? | Partly, through a transport decorator (alternative D), but not correctly: the `ts` and `/sync` rules need to know the endpoint, and the identity would have to travel through a `ThreadLocal`. The design belongs in `matrix-core`. |

## Decisions

1. **Names**: `ApplicationService`, `senderClient()`, `client(UserId)`, `client(UserId, DeviceId)`, `MatrixClientFactory#applicationService(String)`. `ping` returns the `Duration` of the response, its only field.
2. **Account management**: blocked in the SDK on AS clients (`UnsupportedOperationException`). Kept after the tests against Synapse, which does not refuse it.
3. **Namespace check**: no local check. The SDK relies on the server error (`M_EXCLUSIVE` / `M_FORBIDDEN`) and does not take the registration namespace patterns.
4. **AS login** (`POST /login` with `m.login.application_service`): left out of the first version, required before the final version, and since implemented as `ApplicationService#login` (see [Logging a user in](#logging-a-user-in)).
5. **Homeserver → AS side**: never handled by the SDK, in any module. The SDK is limited to client → homeserver communication, whether the client is an application service or a regular user. The Application Service API endpoints (transactions, user and room alias queries, ping, third-party lookups) are implemented by each application service project.
