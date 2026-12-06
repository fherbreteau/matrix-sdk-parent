# Getting started

This guide builds a synchronous client with the SDK's JDK HTTP transport and Jackson 2 JSON codec. It uses username/password login; use a fixed access token instead when your application owns the login flow.

## Requirements

- Java 21 or later.
- A homeserver implementing Matrix Client-Server API v1.10 or later.
- `matrix-core`, `matrix-model`, one JSON codec provider, and one HTTP transport provider on the classpath.

## Create a client

Add `matrix-core`, `matrix-http-jdk`, and `matrix-json-jackson2` to your build. These provider modules register themselves with `ServiceLoader`; when exactly one provider of each SPI is present, the factory selects them automatically.

```java
import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.MatrixClientFactory;

public class GettingStarted {
    public static void main(String[] args) {
        try (MatrixClient client = MatrixClientFactory.factory("https://matrix.example.org")
                .withUsernamePassword("alice", "secret")
                .build()) {
            System.out.println(client.getVersions().versions());
        }
    }
}
```

`MatrixClient` is `AutoCloseable`; use try-with-resources to release client resources. When the classpath contains multiple providers, select the desired `JsonCodec` and `Transport` explicitly with the factory's `jsonCodec(...)` and `transport(...)` methods.

## Authentication choices

For a pre-existing access token and its user ID, configure `.withAccessToken("@alice:example.org", accessToken)`. For password login, `.withUsernamePassword(username, password, true)` enables use of refresh tokens when supported. Protect credentials and tokens as secrets; do not log them.

## Discovery

The factory accepts an HTTP or HTTPS homeserver base URL. Discovery is disabled by default; call `.discover(true)` to enable Matrix server discovery before normal API requests. The client also exposes discovery and version information through `getServerDiscoveryInformation()`, `getServerSupportInformation()`, `getPolicyServer()`, and `getVersions()`.

## Client lifetime and concurrency

The client and its event mapper are designed to be reused across requests. The mutable `MatrixClientFactory` is not specified as thread-safe; configure and build it before sharing the resulting client. Closing a client ends local client resources; call `logout()` separately when you intend to end the authenticated homeserver session.

See [authentication](authentication.md), [error handling](errors.md), and [API reference](../api.md) for details.
