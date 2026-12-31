# Compatibility with older homeservers

How the SDK behaves when the homeserver implements an older version of the Matrix specification than the one the SDK is written against (v1.19).

Status: **accepted**, implemented. See [Decisions](#decisions). A few details remain open (see [Remaining open points](#remaining-open-points)) and must be settled before the public API is frozen (see [Why before the API freeze](#why-before-the-api-freeze)).

Sources: [Specification Versions](https://spec.matrix.org/v1.19/#specification-versions), [Deprecation policy](https://spec.matrix.org/v1.19/#deprecation-policy), [`GET /_matrix/client/versions`](https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientversions), [Common error codes](https://spec.matrix.org/v1.19/client-server-api/#common-error-codes), changelogs v1.1 to v1.19.

## Goal

A user connected to a homeserver that implements an older version of the specification, down to the minimum supported version, keeps using the SDK for everything that server supports.

The Javadoc tells the developer in which version each element appeared (`@matrix.added`, `@matrix.changed`, see [`write-javadoc.md`](../../.claude/commands/write-javadoc.md#specification-version-of-each-element)). This document is about what the **SDK itself** does at runtime.

## What the specification guarantees

Certain, from the v1.19 specification:

- **Global versioning since v1.1.** Versions have the form `vX.Y`. Before v1.1, each API had its own `rX.Y.Z` version, and `/versions` may still return such values.
- **A `Y` change is backwards compatible, or "managed" backwards compatible.** Compatibility with *older* versions is not guaranteed: something deprecated in `v1.N` may be removed in `v1.N+1` (usually after one version).
- **A server that advertises a version must implement everything in it, deprecated parts included.** A server advertising both `v1.2` and `v1.3` must still serve what `v1.2` deprecated and `v1.3` removed.
- **Endpoints are versioned individually** (`/v3/sync` may become `/v4/sync` without changing `/v3/profile`).
- **`GET /_matrix/client/versions`** returns `versions` (all supported versions, not only the latest) and `unstable_features`. Since v1.10, the answer may differ when the request is authenticated: servers may enable some unstable features only for some users.
- **Unknown endpoint**: `404` with `M_UNRECOGNIZED`. Known endpoint with the wrong HTTP method: `405` with `M_UNRECOGNIZED`.

Not stated by the specification, **assumed** from usual homeserver behaviour: a server ignores query parameters and JSON body fields it does not know. The request then succeeds without the effect the client asked for.

## Problems to solve

1. **Endpoint missing on the server.** The call fails with `404 M_UNRECOGNIZED`. The caller cannot tell "this server is too old" from "this resource does not exist" unless the SDK says so.
2. **Parameter or field ignored by the server.** No error at all. This is the most dangerous case, because the failure shows up later, elsewhere.
3. **Removed in a newer version, required by an older one.** The SDK must know elements that the current specification no longer documents.
4. **Response fields missing from older servers.** Model records must accept their absence: every field added after the minimum supported version is nullable or optional, whatever the specification says about it being required.
5. **Values unknown to the SDK, from newer servers.** New enum values, event types, `errcode` values, room versions. A Java `enum` cannot represent an unknown value: deserialization fails or loses it.
6. **Room versions.** A separate axis from the specification version (`m.room_versions` in `GET /capabilities`). Out of scope here, but the SDK must not refuse a room whose version it does not know.

## Decisions

### 1. Minimum supported version: v1.10

The SDK supports homeservers that advertise **v1.10 or later** in `/versions`.

- A server whose `versions` list contains no version greater than or equal to `v1.10` is refused when the client is built, with a dedicated exception (name to be chosen, see [Remaining open points](#remaining-open-points)).
- Historical `rX.Y.Z` values are older than v1.1, so they never satisfy the minimum on their own.
- Javadoc consequence: the baseline of the `@matrix.added` / `@matrix.changed` convention is **v1.10**. Everything available in v1.10 works on every supported server, so it is not annotated.

### 2. Version detection after discovery and after each login

`GET /_matrix/client/versions` is called **right after discovery**, while the shared context is built (`internal.MatrixContext`, see [application-service-mode.md](application-service-mode.md#internal-structure)). Every client created from that context, including the application service clients, uses the result.

- That first call is made **without authentication**, since it runs before login. That is enough for `versions`. `unstable_features` may differ once authenticated (since v1.10); the SDK only reads it to detect features available ahead of their version (decision 3).
- The versions are **read again, authenticated, after every successful login** (`POST /login`), so that the SDK sees the unstable features of the user and a server upgraded since the previous login. They are **not** read again after a token refresh (`POST /refresh`).
- The authenticated result belongs to the session that logged in, since `unstable_features` may depend on the user.
- **Application service acting as itself** (the `sender_localpart` user, `senderClient()`): it is authenticated by its `as_token` without logging in, so the versions are read authenticated with the `as_token` when the `ApplicationService` is created.
- **Application service acting as a virtual user** (`client(UserId)`): the versions must be those of that user. They are read on first need with a `/versions` call carrying the `as_token` and the `user_id` of the user (identity assertion, which applies to the whole Client-Server API except account management: [Identity assertion](https://spec.matrix.org/v1.19/application-service-api/#identity-assertion)), without login, and kept in a bounded cache ([versions of a virtual user](application-service-mode.md#versions-of-a-virtual-user), test 5 of [Removing unsupported parameters](#removing-unsupported-parameters-instead-of-refusing)).
- The result is exposed to the user (for example `client.serverVersions()` and a comparable `MatrixVersion` type in `matrix-model` that also parses `rX.Y.Z`).

### 3. Feature newer than the server: sent anyway

Each method knows the version that introduced the endpoint or parameter it uses. The SDK does **not** refuse a request because the server does not advertise that version: servers often implement features before advertising the version that introduced them, and no server advertises v1.18 or v1.19 yet ([Synapse compatibility matrix](../synapse-compatibility.md)).

| Server state | SDK behaviour |
|---|---|
| Advertises the version that introduced the feature | Sends the request. |
| Does not advertise it, but advertises in `unstable_features` a flag that the SDK knows to mean "stable identifiers supported early" (proposal past its final comment period, see [Features advertised as unstable](#features-advertised-as-unstable)) | Sends the request with the stable identifiers and logs a `WARNING`: the feature is pre-stable on this server. |
| Advertises neither | Sends the request. The server answers with an error when it does not support the feature (typically `404 M_UNRECOGNIZED` for an endpoint), surfaced as a `ResponseMatrixException` ([exceptions.md](exceptions.md)). For a **parameter or body field**, logs a `WARNING` before sending: the server may ignore it without error. |

- The SDK only uses the **stable identifiers** of the specification. It never uses the vendor-prefixed (unstable) form of a feature.
- When the specification explicitly allows a client to use a feature regardless of `/versions`, the SDK follows the specification. Known case: `use_state_after` (see [Consequences for known cases](#consequences-for-known-cases)).
- This replaces the earlier decision to refuse the request before sending (option B of the initial analysis).

Consequence, certain: the silent case (problem 2) is no longer prevented, only reported. A **parameter or body field** unknown to the server is usually ignored (assumed, see [What the specification guarantees](#what-the-specification-guarantees)), so the request succeeds without the requested effect and no error comes back; the `WARNING` logged before sending is the only trace.

### 4. Removed elements and alternatives: log, keep, retry

- **Element removed from the specification but needed by older servers**: the SDK keeps sending it and logs that it relies on an element removed from the current specification.
- **Error from the server when an alternative exists in the specification**: the SDK logs the error and retries once with the alternative form.
- When the server version shows that the main form is not supported but an alternative is, the SDK uses the alternative directly.

A retry is only allowed when the error proves that the server did not process the request (`M_UNRECOGNIZED`). Other errors are surfaced as they are, because retrying a non-idempotent request such as `POST /createRoom` after a partial success would create a duplicate.

### 5. Unknown values: closed sets follow the specification, open sets are logged

The rule depends on what the specification says about the set of values.

**Closed sets: a Java `enum`, limited to the values of the specification.** When the specification says that a value must be one of the values it defines (`enum` in the OpenAPI schema, or "one of" in the text), the model uses a closed Java `enum` with exactly those values. Examples: key algorithms (`ed25519`, `curve25519`, `signed_curve25519`), presence, room preset, room visibility, membership.

- Other clients are not allowed to extend these sets. A value outside the set is not valid Matrix data.
- A value added by a later version of the specification is supported by an SDK update, made when the SDK supports that version. Until then, the SDK does not know it.
- Consequence, certain: decoding a response that holds such a value fails. A server that implements a newer version than the SDK can send it, and the whole response is lost, not only the element that holds the value.

**Open sets: raw value kept and logged.** When the specification allows values it does not define (namespaced identifiers such as event types, `errcode`, login types, capability names, room versions), an unknown value does not make deserialization fail. The SDK keeps it as a raw value and logs it.

The same unknown value comes back on every `/sync` response, so it is logged once per type and value, not on every occurrence.

### 6. Tests against several server versions with Testcontainers

Behaviour against older servers is tested by starting reference homeservers in Docker containers with [Testcontainers](https://java.testcontainers.org/). The JUnit 5 extension in `matrix-test` provides this infrastructure for integration tests, supporting selection of a pinned Synapse image, configuration of refresh tokens, user registration, the media repository, independent overrides of Synapse v1.164.1's two-parameter Client-Server rate limits, Synapse's admin-only invitation setting, creation of a test account, and up to ten application-service registrations (including none). Unspecified rate-limit fields retain Synapse's defaults.

- Testcontainers is a **test-scope** dependency of `matrix-test`, never of `matrix-core` or `matrix-model`.
- These tests need Docker, so they run in a separate Maven profile. `./mvnw clean verify` keeps working without Docker.
- Homeserver instances are reused only by tests with the same effective startup configuration; tests requesting different versions, features, or application-service registrations receive isolated instances. Shared containers stop when the JUnit launcher session ends.
- The test reads `/versions` from each container instead of relying on a hard-coded mapping between server releases and specification versions.
- The reference server is Synapse. The releases to test, with the specification versions they advertise and their Docker images, are listed in the [Synapse compatibility matrix](../synapse-compatibility.md).

## Consequences for known cases

Cases from the changelogs, for servers between v1.10 (minimum) and v1.19:

| Change | Versions | SDK behaviour on an older server |
|---|---|---|
| Authenticated media: `/_matrix/client/v1/media/download|thumbnail|config|preview_url` replace `/_matrix/media/v3/...` | Added v1.11, `/media/v3` deprecated v1.11 | Alternative exists: on a v1.10 server, the SDK uses the deprecated `/_matrix/media/v3/...` endpoints and logs it (decision 4). |
| `via` replaces `server_name` on `POST /join/{roomIdOrAlias}` and `POST /knock/{roomIdOrAlias}` | `via` added v1.12, `server_name` deprecated v1.12, **removed v1.14** | The SDK keeps sending `server_name` alongside `via` and logs it (decision 4). |
| `use_state_after` on `GET /sync` | Added v1.16 | The specification defines the alternative itself: "Servers MAY implement this parameter ahead of declaring support [...] clients MAY set this parameter to `true` regardless of the `/versions` response", then infer support from the presence of `state_after` in the response, and fall back to `state` and `timeline` when it is missing ([`GET /sync`](https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync)). The SDK always sends it when asked, never refuses it, and the response model exposes both `state` and `state_after`. |
| `device_id` identity assertion for application services | Added v1.17 | Sent anyway (decision 3), with a `WARNING` when a known pre-stable flag is advertised. A server that does not know it probably ignores it, so the request may act without the device (to check with the tests below). See also [application-service-mode.md](application-service-mode.md). |
| `score` parameter of `POST /rooms/{roomId}/report/{eventId}` | Removed v1.18 | Nothing to do if the SDK never sends it. |

Changes before v1.10 (for example `m.mentions`, added in v1.7) are available on every supported server.

## Features advertised as unstable

A server that does not advertise the version that introduced a feature may already implement it, and advertise it in the `unstable_features` of `GET /versions`. `state_after` was in this situation before v1.16. Decision 3 uses these flags.

What the specification says ([Early release of an MSC](https://spec.matrix.org/v1.19/proposals/#early-release-of-an-mscidea), [Unstable endpoints, features and vendor prefixes](https://spec.matrix.org/v1.19/proposals/#unstable-endpoints-features-and-vendor-prefixes)), certain:

- An unstable feature flag is vendor prefixed (for example `org.matrix.mscXXXX`). A feature not listed, or a missing `unstable_features`, means the feature is not supported.
- Before the proposal completes its final comment period (FCP), implementations MUST use unstable identifiers: `/unstable/<prefix>/...` endpoints, vendor-prefixed parameters, properties and values. Stable identifiers are not allowed yet.
- After FCP, implementations may switch to the stable identifiers before the spec release, but are not required to.
- Implementations of unstable features must support the flag disappearing at any time, and a backwards-incompatible change of the proposal changes the flag.

Consequences for the SDK:

- A flag does not always mean that the **stable** request works. Before FCP, the server only understands the prefixed form, which is another API. Assumed, to check per feature: some proposals define a separate flag (often ending in `.stable`) to say that the stable identifiers are supported early.
- The SDK keeps a table, per feature, of the flags that mean "stable identifiers supported", taken from each proposal. Unknown flags are ignored.
- `unstable_features` may depend on the user (since v1.10), while the versions are read without authentication (decision 2). An unstable feature enabled only for some users would not be seen.

Decided (decision 3): a known "stable identifiers supported" flag means the SDK sends the request and logs a `WARNING`; the SDK never uses the prefixed form. The versions are read again after each login, which shows the unstable features of the user (decision 2).

## Removing unsupported parameters instead of refusing

**Superseded** by the new decision 3: the SDK sends unsupported parameters instead of refusing or removing them. Kept for the analysis of the risks and for the tests, which are still useful to know how servers handle unknown parameters.

When a request uses a parameter that the server does not support and the specification gives no alternative, the SDK would remove that parameter, log it, and send the rest of the request instead of refusing it.

**Endpoints are not concerned**: a missing endpoint cannot be removed from the request, so decision 3 keeps applying to them.

**Assumed, to be checked**: removing a parameter gives the same result as sending it to a server that ignores unknown parameters. The difference is that the SDK knows and logs it. If some servers reject unknown parameters with `400` instead, removing them becomes necessary, not just cleaner.

The impact depends on what the parameter does:

| Kind of parameter | Effect of removing it | Candidate behaviour |
|---|---|---|
| Changes the **shape or meaning of the response** without any way for the caller to detect it | The caller receives a valid response and reads it with the wrong meaning. | Refuse. |
| Changes **who acts** or **what is modified** (identity, target) | The request is executed in another context than the one asked for. Example: `device_id` removed, so the request acts without a device and operations that need one fail later with a server error unrelated to the cause. | Refuse, or remove with a `WARNING` log. To decide after the tests. |
| **Improves or refines** the result without changing its meaning (hint, optional filter, extra metadata) | Degraded result, still correct. | Remove and log. |

Each parameter added after v1.10 would be classified in this table, and its Javadoc would say what happens on an older server.

**Tests to run** with Testcontainers (decision 6), on servers advertising a version below the one that introduced each parameter:

1. Send an unknown query parameter and an unknown JSON body field. Check whether the server ignores them or answers `400`.
2. Send `use_state_after=true` to a server advertising a version below v1.16. Check whether `state_after` is present, which shows the server implements the parameter ahead of the version.
3. As an application service, send `device_id` to a server advertising a version below v1.17. Check whether the request succeeds without a device, fails, or uses the device anyway.
4. Repeat on several homeserver implementations when images are available, since behaviour with unknown parameters is not specified.
5. As an application service, call `GET /versions` with the `as_token` and the `user_id` of a virtual user whose unstable features differ from the default. Check whether the answer reflects that user. Compare with a login of the user (`m.login.application_service`). The result decides how an application service client acting as a virtual user reads its versions (decision 2).

   **Answered** (2026-12-31, Synapse `v1.110.0`, `v1.134.0`, `v1.162.0`, `v1.163.0` and `v1.164.1`; the flag `org.matrix.msc3881` enabled for one virtual user with the Synapse admin API `experimental_features`):

   | Releases | `/versions` with the `as_token` and the `user_id` of the user | Login of the user |
   |---|---|---|
   | `v1.134.0` to `v1.164.1` | Accepted, reports the flag of the user | Same answer |
   | `v1.110.0` | Accepted, no per-user difference | Same: this release reports no per-user difference for this flag |

   The `as_token` without `user_id`, and requests without authentication, do not report the flag. From `v1.134.0`, a `user_id` that the application service has not registered, or outside its namespaces, is refused with `403 M_FORBIDDEN`; `v1.110.0` accepts it. Identity assertion therefore gives the answer of a login, without creating a device.

## Remaining open points

- ~~**Exception names**~~: decided, `UnsupportedServerMatrixException` for a server below the minimum version (decision 1), see [exceptions.md](exceptions.md). No exception for unsupported features: decision 3 sends the request.
- ~~**Logging API**~~: decided, `System.Logger` (in `java.base`, routed to `java.util.logging` or to the backend chosen by the application), one logger per class, named after it. `WARNING`: pre-stable feature, parameter newer than the server, retry after `M_UNRECOGNIZED`, server versions not readable after login. `INFO`: use of a removed or deprecated element. `DEBUG`: unknown identifier (event type, message type, encryption algorithm, verification method, error code, login type, capability name, room version), once per kind and value, at most 1000 entries; other open-set fields keep the value without logging.
- ~~**Representation of unknown values of open sets**~~ (decision 5; closed sets are Java `enum`s): decided, plain `String`, with constants for the known values where useful. Unknown event types are covered by [event-content-typing.md](event-content-typing.md).
- ~~**Server upgrade while the application runs**~~: decided, the versions are read again after each login (decision 2). Those of an application service virtual user are read once, until evicted from the cache.

## Why before the API freeze

- Turning a Java `enum` of the public model into an open type later breaks the code that uses it (`switch` without `default`, `values()`, `==` comparisons). Source and binary incompatible.
- Making a record component optional later (`T` to `Optional<T>`, or a primitive to a wrapper) breaks source and binary compatibility.
- The exceptions of decisions 1 and 3 change the `@throws` contract of every affected method.

## Implementation

| Element | Where |
|---|---|
| `MatrixVersion`, `VersionsResponse.supports` | `matrix-model`, package `discovery` |
| Versions read after discovery and after each login, minimum checked, `MatrixClient.serverVersions()` | `matrix-core`, `internal.ServerCompatibility` and `internal.LoginAwareTransport`. A failure to read them after a login keeps the previous ones and is logged. |
| Features newer than v1.10 and their "stable identifiers supported" flags | `internal.ServerFeature`: authenticated media (`org.matrix.msc3916.stable`), custom profile fields (`uk.tcpip.msc4133.stable`), mutual rooms (`uk.half-shot.msc2666.query_mutual_rooms.stable`). Flags taken from the proposals. |
| Parameters logged as newer than the server | thumbnail `animated`, `additional_creators` on room creation and upgrade |
| Deprecated `/_matrix/media/v3` download, thumbnail, configuration and URL preview | Used on a server which does not support authenticated media, or once after `M_UNRECOGNIZED` |
| `server_name` | Always sent alongside `via` on join and knock |
| Versions of an application service virtual user | `internal.VirtualUserVersions`, read with identity assertion on first need |

`serverVersions()` is the version list of one client: a client built with an access token never reads it authenticated, and a virtual user client reads it on first need.

## Related documents

- [`write-javadoc.md`](../../.claude/commands/write-javadoc.md#specification-version-of-each-element): `@matrix.added` / `@matrix.changed` convention, baseline v1.10.
- [extension-api.md](extension-api.md): JSON codecs and add-on model types.
- [room-version-features.md](room-version-features.md): operations that depend on the room version are checked against the room, not the server versions, and refused locally.
- [application-service-mode.md](application-service-mode.md): shared context built once, `device_id` identity assertion added in v1.17.
- [sync-async-endpoints.md](sync-async-endpoints.md): media endpoints and their deprecated counterparts.
