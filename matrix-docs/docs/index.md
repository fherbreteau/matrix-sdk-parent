# Matrix Java SDK

A Java client library for the [Matrix Client-Server API](https://spec.matrix.org/v1.19/client-server-api/), for regular users and for application services acting as clients.

!!! warning "Pre-release"
    The SDK is under active development and has not been released yet. Its API is not stable and may change without
    notice. This documentation is a skeleton: the guides will be written once the API is stable.

## Highlights

- **Java 21+**, with a synchronous API designed for virtual threads (an asynchronous variant is planned).
- **Minimal dependencies**: the core depends only on the JDK (`java.base`, `java.net.http`).
- **Pluggable JSON and HTTP libraries**: pick a JSON codec and an HTTP transport module, discovered through
  `ServiceLoader`.
- **Matrix specification v1.19** as reference, with homeservers implementing v1.10 or later supported.
- **Application service mode**: one client acting for several virtual users.

## Modules

| Module | Content |
|---|---|
| `matrix-model` | Records of the Matrix specification: identifiers, request and response bodies, events |
| `matrix-core` | The client (`MatrixClient`, `MatrixClientFactory`) and the service interfaces of the JSON codecs and HTTP transports |
| `matrix-http-jdk`, `matrix-http-okhttp`, `matrix-http-apache5` | HTTP transports (not available yet) |
| `matrix-json-jackson2`, `matrix-json-jackson3`, `matrix-json-gson`, `matrix-json-jsonb` | JSON codecs (`matrix-json-jackson2` available; other providers planned) |

## Where to go next

- [Installation](installation.md)
- [Getting started](guide/getting-started.md)
- [Compatibility](compatibility.md)
- [Source code on GitHub](https://github.com/fherbreteau/matrix-sdk-parent)
