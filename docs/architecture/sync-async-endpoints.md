# Client-Server endpoints: synchronous or asynchronous?

Status: **asynchronous variants of the operations with one result implemented; the dedicated asynchronous components remain open**

## Current implementation

`matrix-core` exposes a blocking API, the default, and an asynchronous view (`MatrixClient#async()`, `ApplicationService#async()`, package `core.async`) with a `CompletableFuture` variant of every operation which calls the homeserver and completes with one result. `InteractiveAuthentication` drives User-Interactive Authentication as a blocking stateful object over any operation accepting authentication data, and `MatrixClient#authenticationFallbackUri` gives the web fallback address of a stage. The OAuth 2.0 sign-in (`OAuth2Login`) polls the device authorization grant asynchronously. It does not yet provide a managed `/sync` background loop, page streams, 3PID validation as a flow or an event send queue; the sections about them are architectural analysis, not a description of shipped behavior.

### Shared execution of both forms

- An implementation builds an `ApiCall`: the request and the function reading its response. The blocking form sends it with `Transport.execute` on the calling thread, the asynchronous form with `Transport.executeAsync`, so both have the same checks, requests and errors.
- The asynchronous form prepares the call on a virtual thread, because preparing may block: first login, account lookup of an application service, server versions of a virtual user. No executor is configurable: the SDK owns none to close.
- Operations needing several requests (room version, media fallback) chain them as futures.
- Cancelling the returned future cancels the request in flight. What is shared between requests (login of a session, token refresh, server versions) is not cancelled with one of them.
- Failures complete the future with the exception of the blocking form, never wrapped by the SDK and never thrown by the call.
- Every new operation with one result comes with its variant; `AsyncParityTest` fails otherwise.

Before adding a managed sync loop or another dedicated component, complete and accept its design. The managed `/sync` design must decide token advancement, reconnect/backoff and 429 behavior, shutdown and cancellation guarantees, and event publication/backpressure.

Analysis of the [Client-Server API v1.19](https://spec.matrix.org/v1.19/client-server-api/) to decide which API shape the SDK should expose for each endpoint.

Source: OpenAPI definitions `data/api/client-server/*.yaml` of the [`v1.19` tag](https://github.com/matrix-org/matrix-spec/tree/v1.19/data/api/client-server) of the `matrix-org/matrix-spec` repository.

## Framing

Every endpoint of the spec is an HTTP request/response exchange, `/sync` included. The "synchronous or asynchronous" question is therefore a client-side concern, not a protocol one. Three criteria settle it:

1. **Does the server hold the request open?** (long polling, waiting for a remote server or for an upload). A thread blocked for 30 s per request is not an issue with virtual threads, but it is with a classic thread pool.
2. **Does the result depend on an event outside the request?** (human action, another device, content of a `/sync` response). The client must then wait, poll or react, which a plain call cannot do.
3. **Does the caller need the result to proceed?** Typing notifications or read receipts can be sent without waiting for the response.

An endpoint that meets none of these criteria only needs a synchronous method. Its `CompletableFuture` variant is the generic one described above.

## 1. Requests held open by the server → native asynchronous support is relevant

| Endpoint | Mechanism | Recommendation |
|---|---|---|
| `GET /_matrix/client/v3/sync` | `timeout` parameter (ms, **default 0**: immediate response). Long polling requires a non-zero `timeout`. Ignored when `full_state=true`. | Synchronous single-call method **and** a background loop component: chaining `next_batch` → `since`, recovery after errors, 429 handling, clean shutdown, event publishing (listeners or `Flow.Publisher`). This is the main asynchronous use case. |
| `GET /_matrix/client/v1/media/download/{serverName}/{mediaId}[/{fileName}]` | `timeout_ms` (default 20,000): waits for the media to be uploaded. 504 `M_NOT_YET_UPLOADED` when it expires. | Asynchronous variant is useful. The body is binary and must be read as a stream (see § 2). |
| `GET /_matrix/client/v1/media/thumbnail/{serverName}/{mediaId}` | Same `timeout_ms` and same 504. | Same. |
| `POST /_matrix/client/v3/keys/query` | `timeout`: wait for remote servers (10 s recommended). | Usually called in the background (§ 4). The synchronous method is enough, called from the background task. |
| `POST /_matrix/client/v3/keys/claim` | Same `timeout`. | Same. |
| `GET /_matrix/client/v3/events` | Long polling (`timeout`). **Deprecated.** | Do not implement. |
| `GET /_matrix/client/v3/events?room_id=` (peeking) | Long polling (`timeout`). The spec announces its future deprecation, with no replacement. | Do not implement, or only later as an option. |

**Consequence for the transport**: the HTTP timeout must be settable **per request** and be greater than the timeout requested from the server. An HTTP client configured with a global read timeout of 30 s will make a `/sync?timeout=30000` fail. Today, `HttpRequest` carries no timeout.

## 2. Large binary content → streaming

This case is about the body representation more than the synchronous/asynchronous choice.

| Endpoint | Specifics |
|---|---|
| `POST /_matrix/media/v3/upload` | Direct upload as `application/octet-stream`. |
| `POST /_matrix/media/v1/create` then `PUT /_matrix/media/v3/upload/{serverName}/{mediaId}` | Two-step upload (since v1.7): `create` reserves an `mxc://` URI valid until `unused_expires_at`. The `PUT` may come much later. Errors: 409 `M_CANNOT_OVERWRITE_MEDIA`, 429 when too many uploads are pending. |
| `GET .../v1/media/download/...`, `.../thumbnail/...` | Binary response, possible 307/308 redirects. |

**Consequence**: `HttpRequest` and `HttpResponse` currently carry `String` bodies. Media requires a binary or streamed body (`InputStream`, `byte[]`, `Flow.Publisher<ByteBuffer>`). This is an SPI contract change, to be made before the API is frozen.

The `/_matrix/media/v3/download|thumbnail|preview_url|config` endpoints are **deprecated** in favor of their authenticated `/_matrix/client/v1/media/...` counterparts (added in v1.11). The SDK still uses them on v1.10 servers, which do not have the authenticated endpoints (see [server-version-compatibility.md](server-version-compatibility.md#consequences-for-known-cases)).

## 3. Flows depending on an external event → multi-step flows

Each call is synchronous, but the overall operation waits for an external action: a human, another device or a browser.

| Flow | Endpoints | Wait |
|---|---|---|
| User-Interactive Authentication (UIA) | `POST /register`, `POST /delete_devices`, `DELETE /devices/{deviceId}`, `POST /account/password`, `POST /account/deactivate`, `POST /keys/device_signing/upload`, 3PID operations… | 401 response with `flows` and `session`. The client must chain the stages, some of which wait for a human (clicking an email link for `m.login.email.identity`, captcha, terms of service). |
| 3PID validation | `POST /register/email/requestToken`, `/account/password/email/requestToken`, `/account/3pid/email/requestToken` (and `msisdn` variants) | Indefinite wait for the user to validate. |
| OAuth 2.0 – authorization code | `GET /_matrix/client/v1/auth_metadata`, then the authorization server's OAuth endpoints | Wait for the browser to come back (redirect). |
| OAuth 2.0 – device authorization grant (RFC 8628, v1.18) | `device_authorization_endpoint`, then `token_endpoint` | Periodic **polling** according to `interval`, handling `authorization_pending` / `slow_down`. Typically asynchronous. |
| Legacy SSO | `GET /login/sso/redirect[/{idpId}]` | The browser comes back with a `loginToken`, then exchanged through `POST /login`. |

**Implemented for UIA**: `InteractiveAuthentication`, blocking, without asynchronous variant. Solving the stages stays with the application.

**Recommendation**: model these flows as stateful objects (current stage, `session`, method to submit the next stage) rather than as a single call. A `CompletableFuture` version can be layered on top for the device grant, where the SDK can poll on its own.

## 4. Background maintenance driven by `/sync` → asynchronous orchestration

These calls are ordinary request/response calls, triggered by the content of `/sync` responses rather than by the user.

| Trigger in `/sync` | Endpoint(s) |
|---|---|
| Low `device_one_time_keys_count`, `device_unused_fallback_key_types` | `POST /keys/upload` |
| `device_lists.changed` / `left` | `POST /keys/query`, `GET /keys/changes` (`from`/`to` = sync tokens) |
| Olm session setup | `POST /keys/claim`, `PUT /sendToDevice/{eventType}/{txnId}` |
| Access token expiry (`expires_in_ms`) or 401 `M_UNKNOWN_TOKEN` | `POST /refresh` |

**Watch out: `POST /refresh`.** The old refresh token is revoked as soon as the new token is used, and an already-used token returns 401 `M_UNKNOWN_TOKEN`. If several concurrent requests receive a 401 at the same time, they must trigger **a single** refresh, shared by all of them. This concurrency constraint applies to both modes.

The E2EE part (Olm/Megolm) requires a cryptographic library and is out of scope for `matrix-core`. The endpoints themselves remain in scope.

## 5. Calls that do not need the result → convenience asynchrony

| Endpoint | Note |
|---|---|
| `PUT /rooms/{roomId}/typing/{userId}` | `timeout` in the body = how long the typing state is displayed, with no server-side wait. Rate-limited (429): batch or space out on the client side. |
| `POST /rooms/{roomId}/receipt/{receiptType}/{eventId}` | Read receipt. |
| `POST /rooms/{roomId}/read_markers` | |
| `PUT /presence/{userId}/status` | |

A synchronous method is enough. An asynchronous variant avoids blocking a UI thread, but brings nothing to a bot.

## 6. Sending events → synchronous, with an optional send queue

`PUT /rooms/{roomId}/send/{eventType}/{txnId}`, `PUT /rooms/{roomId}/state/{eventType}/{stateKey}` and `PUT /rooms/{roomId}/redact/{eventId}/{txnId}` are idempotent thanks to the `txnId`. Resending with the same `txnId` does not create a duplicate.

- For a bot or a script, the synchronous call is enough.
- For an interactive application, an asynchronous send queue is relevant: local echo, automatic resend with the same `txnId` after a network error or a 429, order preserved per room. It is built on top of the synchronous API.

The SDK must generate the `txnId` and keep it across attempts.

## 7. Pagination → lazy synchronous iterator

| Endpoint | Tokens |
|---|---|
| `GET /rooms/{roomId}/messages` | `from` / `to` / `dir`, `end` |
| `GET /rooms/{roomId}/context/{eventId}` | `start` / `end` |
| `GET /_matrix/client/v1/rooms/{roomId}/relations/{eventId}[/{relType}[/{eventType}]]` | `from` / `to` / `next_batch` |
| `GET /_matrix/client/v1/rooms/{roomId}/threads` | `from` / `next_batch` |
| `GET /_matrix/client/v1/rooms/{roomId}/hierarchy` | `from` / `next_batch` |
| `GET` / `POST /publicRooms` | `since` / `next_batch` |
| `GET /_matrix/client/v1/mutual_rooms` (v1.19) | `from` / `next_batch` |
| `GET /notifications` | `from` / `next_token` |
| `POST /search` | `next_batch` |

Recommendation: one synchronous method per page, plus a lazy `Iterator`/`Stream` chaining the pages. The asynchronous variant has no specific need here.

## 8. Simple request/response → synchronous

All other endpoints. They return an immediate response, with no server-side wait and no external dependency. The generic `CompletableFuture` variant is enough.

- **Discovery and metadata**: `/.well-known/matrix/client`, `/.well-known/matrix/support`, `/versions`, `/capabilities`, `GET /login` (flows), `/_matrix/client/v1/auth_metadata`, `/_matrix/client/v1/media/config`.
- **Session**: `POST /login`, `POST /logout`, `POST /logout/all`, `GET /account/whoami`, `POST /_matrix/client/v1/login/get_token`, `GET /register/available`, `GET /_matrix/client/v1/register/m.login.registration_token/validity`.
- **Rooms**: `POST /createRoom`, `POST /join/{roomIdOrAlias}`, `POST /rooms/{roomId}/join|leave|forget|invite|kick|ban|unban`, `POST /knock/{roomIdOrAlias}`, `GET /joined_rooms`, `POST /rooms/{roomId}/upgrade`, `GET /_matrix/client/v1/room_summary/{roomIdOrAlias}`.
- **State and events**: `GET /rooms/{roomId}/state[/{eventType}/{stateKey}]`, `GET /rooms/{roomId}/event/{eventId}`, `GET /rooms/{roomId}/members`, `GET /rooms/{roomId}/joined_members`, `GET /_matrix/client/v1/rooms/{roomId}/timestamp_to_event`.
- **Directory**: `/directory/room/{roomAlias}`, `/rooms/{roomId}/aliases`, `/directory/list/room/{roomId}`, `POST /user_directory/search`.
- **Profile, account data, tags**: `/profile/{userId}[/{keyName}]`, `/user/{userId}/account_data/...`, `/user/{userId}/rooms/{roomId}/account_data/...`, `/user/{userId}/rooms/{roomId}/tags/...`, `GET /presence/{userId}/status`.
- **Filters**: `POST /user/{userId}/filter`, `GET /user/{userId}/filter/{filterId}`.
- **Devices**: `GET /devices`, `GET|PUT /devices/{deviceId}`. Deletion goes through UIA (§ 3).
- **Push notifications**: `/pushers`, `/pushers/set`, `/pushrules/...`.
- **Key backup**: `/room_keys/version[/{version}]`, `/room_keys/keys/...`.
- **Miscellaneous**: `GET /voip/turnServer`, `POST /user/{userId}/openid/request_token`, `/rooms/{roomId}/report/{eventId}`, `/rooms/{roomId}/report`, `/users/{userId}/report`, `GET /admin/whois/{userId}`, `/thirdparty/...`, `GET /media/preview_url`, `GET /account/3pid`, `POST /account/3pid/bind|unbind`.

## Cross-cutting concerns

- **Rate limiting**: any endpoint may return 429 `M_LIMIT_EXCEEDED` with `retry_after_ms` and/or `Retry-After`. The opt-in `RetryPolicy` (`MatrixClientFactory#retryPolicy`) retries 429 answers: synchronous callers wait on their thread, asynchronous calls schedule the next attempt, and cancellation reaches the delay. Without a policy, nothing is retried.
- **Cancellation**: cancelling the future of an asynchronous operation, long downloads included, reaches the transport. The managed `/sync` loop still needs its cancellation behavior defined.

## Design summary

| API shape | Endpoints |
|---|---|
| Synchronous method | **All** |
| Generic `CompletableFuture` variant (implemented) | All operations with one result |
| Dedicated asynchronous component | `/sync` loop; media download with `timeout_ms`; event send queue; E2EE maintenance driven by `/sync`; device authorization grant |
| Stateful flow object | UIA, 3PID validation, OAuth/SSO login, two-step media upload |
| Lazy iterator | Paginated endpoints (§ 7) |

Resulting SPI contract changes, to be decided **before** the public API is frozen:

1. `HttpRequest`: per-request timeout.
2. `HttpRequest` / `HttpResponse`: binary or streamed body, in addition to the text body.
3. `Transport`: an `executeAsync` method with a default implementation, which each transport can override with its library's native asynchronous support.
