# HTTP transport resource lifecycle

Status: implemented for the core SPI, JDK HTTP transport, and Matrix client factory

## Context

HTTP providers may own resources that must be released, including connection pools, executors, and sockets. The JDK-backed provider owns the `HttpClient` created by its no-argument constructor. When a provider is selected automatically with `ServiceLoader`, application code usually retains the `MatrixClient`, not the provider instance, so the client must expose the lifecycle operation.

Providers may also be injected directly through `MatrixClientFactory.transport(...)`. Such a provider can be shared or managed by the application, so the SDK must not assume ownership of it.

## Decision

1. `Transport` extends `AutoCloseable` and has a no-op default `close()` method. This preserves compatibility for existing implementations and test doubles that do not own closeable resources.
2. Each provider closes the resources it owns when its `close()` method is called. In particular, `JdkHttpTransport.close()` closes its `HttpClient`, whether created internally or injected. Therefore, an injected client must be considered transferred to the transport's lifecycle and should not be shared beyond it. Since `HttpClient.close()` was introduced in Java 21, this module's minimum supported JDK is Java 21.
3. `MatrixClient` extends `AutoCloseable` and provides a default no-op `close()` without checked exceptions, preserving compatibility for external implementations. The SDK implementation overrides it to close owned resources.
4. `MatrixClientFactory` marks a transport loaded by `ServiceLoader` as SDK-owned. The resulting `MatrixClient.close()` closes the owned transport.
5. A transport supplied through `MatrixClientFactory.transport(...)` is caller-owned. Closing the resulting client does not close that transport.
6. Decorators that wrap a transport forward `close()` to their delegate. This keeps the actual provider's resources reachable through SDK wrappers.
7. Streaming responses must be closed before the transport: see the [HTTP transport contract](http-transport-contract.md#streaming).
8. Applications should stop submitting work and wait for outstanding asynchronous operations before closing the client. The lifecycle API does not promise that close drains or waits for pending operations.

## Usage

```java
try (MatrixClient client = MatrixClientFactory.factory("https://matrix.example")
        .jsonCodec(codec)
        .withAccessToken(userId, accessToken)
        .build()) {
    // Use the client.
}
```

The factory-selected transport is closed when the client exits the try-with-resources scope. If a transport is explicitly injected, close it separately according to the application's ownership policy:

```java
try (Transport transport = new JdkHttpTransport(configuredHttpClient)) {
    try (MatrixClient client = MatrixClientFactory.factory("https://matrix.example")
            .jsonCodec(codec)
            .transport(transport)
            .withAccessToken(userId, accessToken)
            .build()) {
        // Use the client; closing it does not close the injected transport.
    }
}
```

## Compatibility

- Existing `Transport` implementations inherit a no-op close method, so they remain source-compatible and binary-compatible with the added default method.
- Existing `MatrixClient` implementations inherit the new default no-op close operation and remain source- and binary-compatible. They must override it only if they own resources.
- The `MatrixClientFactory.transport(...)` ownership behavior is explicit: the caller retains ownership. No existing injected transport is closed implicitly.
- No serialization behavior changes.
- The lifecycle contract belongs to the core SPI and client abstractions; it is not transport-provider-specific and should not be implemented through provider inheritance.

## Implementation status and follow-up

Implemented in `Transport`, `MatrixClient`, `MatrixClientFactory`, `MatrixClientImpl`, `RefreshOnUnauthorizedTransport`, and `JdkHttpTransport`. Other providers should override `close()` when they own resources (for example, Apache HttpClient); their lifecycle must be covered by tests before claiming they release all provider resources. The SDK-owned flag must also be preserved if future factory or builder APIs can replace or wrap a discovered provider.
