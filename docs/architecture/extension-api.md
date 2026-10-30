# Extension API for add-on modules

What `matrix-core` and the JSON codec modules expose so that separate add-on modules can extend the SDK.

Status: **open**. Must be decided **before the public API of `matrix-core` is frozen** (first non-snapshot release). Once a type is exposed to add-ons, it falls under the same compatibility rules as the rest of the public API.

## Context

The SDK covers client → homeserver communication only (see [`ai-review.md`](../../ai-review.md)). Some features that are still client-side may be added later as **add-on modules**, outside the existing modules. They extend `matrix-core`, `matrix-model` and the JSON codecs with their own parts.

First known candidate: the [Identity Service API v1.19](https://spec.matrix.org/v1.19/identity-service-api/), which a client calls directly, on another server than its homeserver.

The Client-Server endpoints that only *mention* an identity server stay in `matrix-core`, because the client sends them to its homeserver. Examples: `id_server` / `id_access_token` in `POST /account/3pid/email/requestToken`, and `POST /account/3pid/bind`.

## Problem

An add-on needs the same building blocks as `matrix-core`:

| Building block | Where it is today | Where it is planned |
|---|---|---|
| HTTP transport | Public SPI `transport.HttpTransport` | Unchanged |
| JSON codec | Public SPI `codec.JsonCodec` | Unchanged |
| Request construction (path, query parameters, headers) | Inline in `internal.MatrixClientImpl` | `internal.RequestFactory` ([application-service-mode.md](application-service-mode.md#internal-structure)) |
| Mapping of error responses (`errcode`, HTTP status) to `MatrixException` | Not centralised | Decided: `matrix-core` maps the error responses. The `HttpTransport` returns every HTTP response, whatever its status, and only throws when it cannot communicate with the server (connection, timeout, I/O). `matrix-core` decodes the body of a response with a status >= 400 through the `JsonCodec` and throws the matching subclass of `MatrixException`. The error body (`errcode`, `error`, `retry_after_ms`, `soft_logout`, other fields) is an `internal` type of `matrix-core`, not public model. Exception hierarchy: [exceptions.md](exceptions.md). For add-on modules, whether this mapping is exposed is part of question 1 below. |
| 429 handling and retry policy | Not implemented | Shared context ([sync-async-endpoints.md](sync-async-endpoints.md#cross-cutting-concerns)) |
| Canonical JSON writer, used by the JSON codec modules | Not implemented | Public tool in `matrix-core` ([event-content-typing.md](event-content-typing.md#serialization-matrix-canonical-json)) |
| Shared configuration (transport, codec, discovery) | Inside `MatrixClientImpl` | `internal.MatrixContext` ([application-service-mode.md](application-service-mode.md#internal-structure)) |

Everything that is planned in `internal` is **not** available to an add-on. Without a decision, an add-on has to reimplement request construction, error mapping and retries, or depend on `internal` packages, which has no stability guarantee.

The Identity Service API also has its own needs, which the core does not have:

- **Another base URL**: the identity server, not the homeserver.
- **Another authentication**: an identity server access token, obtained by exchanging an OpenID token. The client asks its homeserver for the OpenID token with [`POST /user/{userId}/openid/request_token`](https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3useruseridopenidrequest_token), then exchanges it with [`POST /_matrix/identity/v2/account/register`](https://spec.matrix.org/v1.19/identity-service-api/#post_matrixidentityv2accountregister).

## Questions to decide

1. **Exposed building blocks**: which ones become public API for add-ons? Request construction, error mapping, retry policy, shared context. In which package (for example a dedicated `core.spi` package)? With which stability level?
2. **Shared configuration**: how does an add-on reuse the transport, codec and retry policy of an existing `MatrixClient` or `ApplicationService`, without the user configuring them twice?
3. **JSON codecs**: `JsonCodec` is generic (`deserialize(String, Class<T>)`), but the codec modules are not written yet. If a codec maps types through generic record handling, add-on model types work as they are. If it needs per-type adapters, add-ons need a way to contribute their own adapters (for example through `ServiceLoader`), one per codec library. For **event contents**, this is settled by [event-content-typing.md](event-content-typing.md#decisions): codecs decode event contents as an ordered `Map<String, Object>` (other add-on model types are still decoded by the codecs, so the generic-versus-adapter question above remains for them), and add-ons register their event types in the `matrix-core` type registry through `ServiceLoader`.
4. **Module layout and dependency rules**: for example `matrix-identity-model`, `matrix-identity-core`, and add-on parts of each codec module. They must be consistent with the existing rules: model without dependency, core depending on model only, implementations depending on core plus one third-party library.

## Options to study

| Option | Summary | Main drawback |
|---|---|---|
| A. Nothing exposed | Add-ons reimplement what they need on top of `HttpTransport` and `JsonCodec`. | Duplicated code, and behaviour that differs from the core (errors, retries). |
| B. Public extension package | The building blocks move from `internal` to a dedicated exported package, documented as an API for add-ons. | Larger frozen API surface. |
| C. JPMS qualified exports | `exports ...internal to matrix.identity.core;` | Only works for add-on modules known when the core is released, and requires `module-info.java`, which does not exist yet (see `AGENTS.md`, known gaps). |

No recommendation yet: the Identity Service API is not a priority, and the choice depends on the final shape of `MatrixContext` and `RequestFactory` in the core.

## Related documents

- [application-service-mode.md](application-service-mode.md): introduces `internal.MatrixContext` and `internal.RequestFactory`.
- [sync-async-endpoints.md](sync-async-endpoints.md): SPI contract changes to decide before the API freeze (timeout, binary body, `executeAsync`).
- [server-version-compatibility.md](server-version-compatibility.md): forward compatibility of the model (open enumerations, unknown fields), which also constrains the JSON codecs.
- [event-content-typing.md](event-content-typing.md): type registry for event contents, which add-on modules would extend with their own event types.
- [room-state-management.md](room-state-management.md): future optional module built on top of `matrix-core`, another consumer of the extension API.
