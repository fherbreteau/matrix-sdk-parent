# Matrix Java SDK

A Java client library for the [Matrix Client-Server API](https://spec.matrix.org/v1.19/client-server-api/), for regular users and for application services acting as clients.

!!! warning "Pre-release"
    The SDK is under active development and has not been published to Maven Central. Its API may change before the first release.

## Highlights

- **Java 21+** with blocking request/response APIs and their [asynchronous variants](guide/async.md) based on JDK `CompletableFuture`.
- **Pluggable providers**: JSON and HTTP implementations are selected explicitly or discovered through `ServiceLoader`.
- **Matrix specification v1.19** as reference, supporting homeservers implementing v1.10 or later.
- **Event content mapping** from raw event JSON into known model types, while preserving unknown or nonconforming content.
- **Room operations and broad endpoint coverage**, with local room-version checks for supported version-dependent operations.

## Modules

| Module | Content |
|---|---|
| `matrix-model` | Matrix identifiers, request and response records, event models, and event mapping contracts |
| `matrix-core` | `MatrixClient`, endpoint management interfaces, authentication, exceptions, and JSON/HTTP SPIs |
| `matrix-http-jdk`, `matrix-http-okhttp`, `matrix-http-apache5` | HTTP transports based on the JDK HTTP client, OkHttp and Apache HttpClient 5 |
| `matrix-json-jackson2`, `matrix-json-jackson3`, `matrix-json-gson`, `matrix-json-jsonb` | JSON codecs based on Jackson 2, Jackson 3, Gson and JSON-B |
| `matrix-tck` | Contracts that the providers of this repository must pass (internal, not published) |
| `matrix-test` | Shared test tooling (internal, not published) |
| `matrix-docs` | User documentation |

## Where to go next

- [Installation](installation.md)
- [Getting started](guide/getting-started.md)
- [Compatibility](compatibility.md)
- [API reference](api.md)
- [Source code on GitHub](https://github.com/fherbreteau/matrix-sdk-parent)
