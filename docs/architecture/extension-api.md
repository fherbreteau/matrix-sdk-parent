# Extension API for add-on modules

What `matrix-core` and the JSON codec modules expose so that separate add-on modules can extend the SDK.

Status: **partially decided**. The first consumers are the application-service mode in `matrix-core` and a future optional room-state module. The project will prefer feature-specific APIs over a generic public extension framework. `matrix-core` retains ownership of transport, codec, discovery, retries, and shared context; room state will consume a narrow event/sync API and may also accept events from external sources such as application-service transactions. The remaining API details must be settled before the public API of `matrix-core` is frozen. Once a type is exposed to add-ons, it falls under the same compatibility rules as the rest of the public API.

## Context

The SDK covers client → homeserver communication only (see [`ai-review.md`](../../ai-review.md)). Some features that are still client-side may be added later as **add-on modules**, outside the existing modules. They extend `matrix-core`, `matrix-model` and the JSON codecs with their own parts.

First known candidate: the [Identity Service API v1.19](https://spec.matrix.org/v1.19/identity-service-api/), which a client calls directly, on another server than its homeserver.

The Client-Server endpoints that only *mention* an identity server stay in `matrix-core`, because the client sends them to its homeserver. Examples: `id_server` / `id_access_token` in `POST /account/3pid/email/requestToken`, and `POST /account/3pid/bind`.

## Decision so far

Do not introduce a generic public extension package for arbitrary add-ons. The application-service API belongs to `matrix-core` as a feature-specific API. A future room-state module remains optional and separate; its integration with core should be limited to the event/sync abstractions it needs, rather than direct access to `Transport`, `JsonCodec`, retries, or `MatrixContext`. It must also be possible to feed it events from an external source, including application-service transactions delivered to the bot project.

Configure application-service support through the existing public factory options, then share transport, codec, discovery, retry policy, and other infrastructure internally. The add-on must not configure a duplicate infrastructure stack or access the shared context directly.

For add-on data models, prefer direct support for ordinary JDK records in every codec. Do not add a separate adapter SPI for each codec library unless a concrete add-on demonstrates that generic model support is insufficient. When the SDK decodes or converts a registered add-on event-content record, it exposes collection values as recursively immutable defensive copies, preserving map order and nulls. Add-on authors are encouraged, but not required, to apply the same defensive-copy convention in their record constructors when practical; direct instances created by add-on code are not frozen by the SDK until they cross an SDK conversion boundary.

The Identity Service API is not the first consumer and remains deferred. Do not define its module layout or APIs until it becomes a concrete project need.

## Problem

Feature-specific APIs in `matrix-core` may need shared implementation building blocks:

| Building block | Where it is today | Direction |
|---|---|---|
| HTTP transport | Public SPI `transport.Transport` | Owned and configured by `matrix-core`; not exposed as a room-state dependency. |
| JSON codec | Public SPI `codec.JsonCodec` | Owned and configured by `matrix-core`; codecs should support add-on JDK record models generically where possible. |
| Request construction (path, query parameters, headers) | Inline in `internal.MatrixClientImpl` | Internal to `matrix-core`; feature-specific APIs construct requests. |
| Mapping of error responses (`errcode`, HTTP status) | Core response handling | Internal to `matrix-core`; add-ons do not receive the shared context or error-mapping machinery directly. |
| 429 handling and retry policy | `internal.RetryingTransport`, configured with `MatrixClientFactory#retryPolicy` | Internal to `matrix-core`; not a generic extension API. |
| Canonical JSON writer | Public utility in `matrix-core` | Remains available to codec implementations; not a general add-on request-building API. |
| Shared configuration (transport, codec, discovery) | Being separated into shared context | Configured through the public `MatrixClientFactory` options and shared internally; not exposed to add-on modules. |

Feature-specific APIs are responsible for composing these building blocks. A room-state module should use only the narrow event/sync API and should accept externally supplied events; it should not reimplement HTTP requests, response error mapping, or retries.

The Identity Service API also has its own needs, which the core does not have:

- **Another base URL**: the identity server, not the homeserver.
- **Another authentication**: an identity server access token, obtained by exchanging an OpenID token. The client asks its homeserver for the OpenID token with [`POST /user/{userId}/openid/request_token`](https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3useruseridopenidrequest_token), then exchanges it with [`POST /_matrix/identity/v2/account/register`](https://spec.matrix.org/v1.19/identity-service-api/#post_matrixidentityv2accountregister).

## Remaining questions

1. **Room-state event/sync API**: determine the narrow public abstractions the optional module needs without exposing `Transport`, `JsonCodec`, retries, or the shared context. The module must also accept externally supplied events, including application-service transactions.
2. **Add-on record coverage**: verify that every codec can decode ordinary JDK record models without codec-specific adapters. Introduce an adapter extension only if a concrete add-on model cannot be supported generically.
3. **Identity Service modules**: defer module names, layout, and codec integration until Identity Service support becomes a concrete requirement. Any future modules must follow the project dependency rules: model without dependencies, core depending on model only, and provider implementations depending on core plus one third-party library.

## Rejected direction

A generic public extension package exposing request construction, error mapping, retry policy, or `MatrixContext` is not planned. It would freeze low-level internals for hypothetical consumers. Likewise, do not use JPMS qualified exports to expose `internal` packages to selected add-ons. If an add-on needs new behavior, prefer a feature-specific API or a narrow event/sync contract designed for that use case.

## Related documents

- [application-service-mode.md](application-service-mode.md): introduces `internal.MatrixContext` and `internal.IdentityTransport`.
- [sync-async-endpoints.md](sync-async-endpoints.md): transport timeout, streaming-body, and asynchronous API decisions.
- [server-version-compatibility.md](server-version-compatibility.md): forward compatibility of the model (open enumerations, unknown fields), which also constrains the JSON codecs.
- [event-content-typing.md](event-content-typing.md): type registry for event contents, which add-on modules would extend with their own event types.
- [room-state-management.md](room-state-management.md): future optional module built on top of `matrix-core`, another consumer of the extension API.
