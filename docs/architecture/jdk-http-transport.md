# JDK HTTP transport implementation plan

Status: implemented in `matrix-http-jdk`
Scope: JDK `HttpClient` implementation of `HttpTransport`

## Goal

Implement the JDK-backed `HttpTransport` SPI in the existing `matrix-http-jdk` Maven module.

The implementation must:

- use only `java.net.http.HttpClient` and Java 21 APIs;
- depend on `matrix-core` and `matrix-model` only as public project dependencies;
- allow an externally configured and instrumented `HttpClient` to be supplied without declaring Micrometer, OpenTelemetry, or any other optional library as a dependency;
- register itself through `META-INF/services/io.github.fherbreteau.matrix_client.core.transport.HttpTransport`;
- support both the synchronous and asynchronous SPI operations;
- preserve the transport contract that error responses are returned to `matrix-core`;
- keep communication failures as `TransportMatrixException`;
- be usable independently of every JSON codec and HTTP implementation.

This module is the intended implementation location. It must not be implemented in `matrix-core`, `matrix-model`, or a codec module.

## Public API and compatibility

The implementation should add no public API to `matrix-core` or `matrix-model`. The public surface of `matrix-http-jdk` is limited to the SPI provider implementation and any documented constructors required for dependency injection in tests.

Compatibility answers:

1. **Existing code:** no break. Applications continue to use `HttpTransport` and select this implementation explicitly or through `ServiceLoader`.
2. **Serialization:** no change. Request and response bodies are already represented by `HttpRequest` and `HttpResponse`.
3. **Binary compatibility:** no core SPI change is required for the first implementation.
4. **Extension:** no core extension is required; the JDK implementation is the transport SPI implementation itself.

## Reference contracts

The implementation will consume the existing contracts in:

- `matrix-core/src/main/java/io/github/fherbreteau/matrix_client/core/transport/HttpTransport.java`
- `matrix-core/src/main/java/io/github/fherbreteau/matrix_client/core/transport/HttpRequest.java`
- `matrix-core/src/main/java/io/github/fherbreteau/matrix_client/core/transport/HttpResponse.java`
- `matrix-core/src/main/java/io/github/fherbreteau/matrix_client/core/transport/HttpMethod.java`
- `matrix-core/src/main/java/io/github/fherbreteau/matrix_client/core/exception/TransportMatrixException.java`

Repository policy for response and communication failures applies:

- an HTTP response, including 4xx and 5xx responses, is returned as `HttpResponse`;
- connection, timeout, cancellation, and I/O failures are converted to `TransportMatrixException`;
- Matrix error status parsing remains in `matrix-core`, not in this module.

Relevant protocol references:

- standard error response: https://spec.matrix.org/v1.19/client-server-api/#standard-error-response
- media download redirects: https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1mediadownloadservernamemediaid
- media upload: https://spec.matrix.org/v1.19/client-server-api/#post_matrixmediav3upload

## Implementation

### 1. Add the module implementation

Create:

- `matrix-http-jdk/src/main/java/io/github/fherbreteau/matrix_client/http/jdk/JdkHttpTransport.java`
- `matrix-http-jdk/src/main/resources/META-INF/services/io.github.fherbreteau/matrix_client/core/transport/HttpTransport`

The provider class will implement `HttpTransport`.

Use a private `HttpClient` field and expose constructor options that do not weaken encapsulation:

- public no-argument constructor creates a shared JDK client with a sensible default configuration;
- public constructor accepting an already configured `HttpClient` for tests and custom applications;
- the implementation and client must be thread-safe and reusable.

Current code note: the no-argument constructor sets `Redirect.NEVER` and does not select HTTP/2 explicitly; the injected-client constructor correctly preserves caller configuration. The response body uses `BodyHandlers.ofByteArray()`, so large media is fully buffered. See the follow-ups in the status summary at the end of this plan before considering production-ready streaming/redirect behavior.

Do not recreate `HttpClient` per request. Do not add third-party dependencies.

The `HttpClient` injection point is the primary instrumentation extension mechanism:

- Micrometer and OpenTelemetry integrations may provide or instrument an `HttpClient` externally, then pass it to `JdkHttpTransport(HttpClient)`;
- OpenTelemetry Java agent bytecode instrumentation can instrument the JDK HTTP client created by the no-argument constructor without compile-time dependencies;
- applications that want to build the client explicitly can configure a custom `Executor`, proxy, SSL context, HTTP version, timeout policy, redirects, authentication, connection pool settings, and instrumentation before constructing the transport;
- this module must not reference any Micrometer or OpenTelemetry package or contain adapter classes for them.

A library that supplies an instrumented client does not need to be represented as a new SPI provider. Construct the transport explicitly and pass it to `MatrixClientFactory.transport(...)`.

The implementation must not cache or duplicate an injected client. It delegates both `send` and `sendAsync` to the supplied instance unchanged, so:

- library-level executor and connection instrumentation remains active;
- Java agents can observe the JDK calls;
- library-specific request attributes or headers remain available in the JDK `HttpRequest`;
- cancellation and `CompletableFuture` behavior remain controlled by the injected client and JDK client.

JDK 21 has no public general-purpose `HttpClient` request/response interceptor API. The plan therefore does not add an SDK-specific interceptor as an ordinary production dependency or speculative public SPI.

### Instrumentation hooks

Support external instrumentation without optional dependencies by keeping these integration surfaces small and standard:

1. **Injected `HttpClient`**
   - accepts a library-configured or library-wrapped JDK client;
   - is the required integration route for custom executors and JDK HTTP client configuration.
2. **Header propagation in `HttpRequest`**
   - copy all SDK and caller-provided headers unchanged;
   - do not strip trace, baggage, tenant, or library-specific headers;
   - do not parse or rewrite header values.
3. **Native JDK cancellation**
   - asynchronous calls return the native `CompletableFuture` pipeline from `sendAsync`;
   - library instrumentation attached to that client can observe or cancel it normally.
4. **Optional builder API**
   - if a public builder is added later, it may accept an `HttpClient` but must not accept, implement, or import Micrometer/OpenTelemetry types;
   - the builder must continue to delegate to the supplied client rather than constructing a second client.

Do not create a public SDK observation interface that libraries can implement only in the plan; if observability becomes a core requirement shared by every transport, it must be designed in `matrix-core` independently and applied consistently to all implementations. That follow-up must be compatibility-reviewed before the public SPI is frozen.

### 2. Map `HttpRequest` to JDK types

Add a private request-builder method that:

- validates that the URI is absolute and uses `http` or `https`;
- maps `HttpMethod.GET`, `POST`, `PUT`, `PATCH`, and `DELETE`;
- copies every request header;
- uses `BodyPublishers.noBody()` when no body is present;
- uses `BodyPublishers.ofString(body, UTF_8)` for textual bodies;
- uses `BodyPublishers.ofByteArray(binaryBody)` for binary bodies;
- rejects a request that contains both body representations, consistently with `HttpRequest`;
- leaves method support explicit rather than using string method mapping.

The JDK client should be configured with HTTP/2 preference. Redirect behavior must be decided and tested:

- media download endpoints may return 307 or 308;
- authentication-sensitive headers must not leak to a redirect host;
- The current implementation uses `Redirect.NEVER`, exposing redirect responses unchanged. This avoids unintended credential forwarding, but means callers do not automatically receive media bytes when a homeserver redirects. A follow-up must add a safe redirect policy or explicit media redirect handling and tests.
The plan assumes preserving `HttpResponse` visibility is preferable until redirect behavior is explicitly covered by tests. Do not silently follow redirects in a way that changes status semantics.

### 3. Implement synchronous execution

`execute(HttpRequest request)` will:

- build `HttpRequest`;
- call `HttpClient.send(request, BodyHandlers.ofByteArray())`;
- map status code, JDK response headers, and response bytes;
- decode the textual representation as UTF-8 for `body`;
- set `binaryBody` to the complete bytes;
- return `HttpResponse` with the response headers represented as the existing one-value-per-name map contract.

The exact `body`/`binaryBody` split should follow the response content type:

- treat textual or JSON Matrix bodies as `body`;
- retain every response as `binaryBody`;
- for unknown or binary content, set `body` to null and `binaryBody` to bytes;
- for textual content, set `body` to decoded UTF-8 and `binaryBody` to bytes.

Do not parse successful or error bodies in this module.

Catch JDK communication failures and convert them to `TransportMatrixException`:

- `InterruptedException`: restore the thread interrupt flag and convert the exception;
- `IOException`: convert it;
- `IllegalArgumentException` or URI construction failures: convert or reject through the existing SDK exception policy, after checking the repository convention for invalid requests.

### 4. Implement asynchronous execution

`executeAsync(HttpRequest request)` will use `HttpClient.sendAsync(request, BodyHandlers.ofByteArray())`.

Map JDK completion results and failures:

- convert each successful `HttpResponse<byte[]>` to the SDK `HttpResponse`;
- convert `IOException`, timeout failures, and transport failures to `TransportMatrixException`;
- preserve the `CompletableFuture` cancellation/completion semantics;
- do not block on the future;
- do not use a virtual-thread executor merely to bridge an asynchronous request.

The JDK implementation owns native `CompletableFuture` behavior. `MatrixClient` can retain its synchronous API and call this method later through the asynchronous API design.

### 5. Register the provider

Add the service file named exactly:

`io.github.fherbreteau.matrix_client.core.transport.HttpTransport`

Its one provider line will be:

`io.github.fherbreteau.matrix_client.http.jdk.JdkHttpTransport`

Keep the public no-argument constructor on the provider class so `ServiceLoader` can instantiate it.

### 6. Maven module configuration

Keep `matrix-http-jdk` in the parent reactor.

Update `matrix-http-jdk/pom.xml` only if it does not already inherit the required test setup:

- retain `matrix-core` and `matrix-model` dependencies;
- use JUnit Jupiter and AssertJ test dependencies;
- add no third-party HTTP library;
- add no test-server dependency if `com.sun.net.httpserver.HttpServer` is sufficient.

The module depends on `matrix-core`, and `matrix-core` already depends on `matrix-model`; remove or avoid duplicate/incorrect dependency declarations rather than introducing module cycles.

## Tests

Add tests under `matrix-http-jdk/src/test/java/io/github/fherbreteau/matrix_client/http/jdk`.

Use a local `com.sun.net.httpserver.HttpServer` with a dynamic ephemeral port. The server must remain local and must not call external services.

Minimum synchronous coverage:

- GET, POST, PUT, PATCH, and DELETE method mapping;
- textual request bodies and UTF-8 encoding;
- binary POST and PUT bodies;
- response status, headers, text body, and binary body;
- JSON and non-UTF-8/binary responses;
- repeated headers;
- HTTP 2xx, 4xx, and 5xx all returned rather than thrown;
- connection refusal converted to `TransportMatrixException`;
- interrupted synchronous execution restores the interrupt status;
- large request and response bodies;
- URI and header validation behavior.

Minimum asynchronous coverage:

- every body and method mapping path;
- successful completion;
- failed completion converted to `TransportMatrixException`;
- cancellation observed without blocking;
- no extra thread/blocking bridge.

Minimum SPI coverage:

- `JdkHttpTransport` is discoverable with `ServiceLoader`;
- the no-argument constructor is usable;
- the implementation is safe for concurrent use;
- the provider file is included in the packaged jar.

Minimum instrumentation integration coverage:

- an injected `HttpClient` instance is used unchanged for both synchronous and asynchronous calls;
- caller and propagation headers remain present on the JDK `HttpRequest`;
- injected executors and timeouts are not replaced by the transport;
- no Micrometer or OpenTelemetry dependency or package is required to compile or package the module.

Where JDK behavior differs from another transport, test only the shared `HttpTransport` contract rather than library-specific details.

## Validation

Run formatting and the narrow module verification:

```bash
./mvnw -DspotlessFiles=matrix-http-jdk spotless:apply
./mvnw -pl matrix-http-jdk -am test
./mvnw -pl matrix-http-jdk -am verify
```

For a focused test class:

```bash
./mvnw -pl matrix-http-jdk test -Dtest=JdkHttpTransportTest
```

If an integration test needs a real Matrix endpoint shape, keep it local and avoid fixed external hosts.

Implementation status: the JDK transport and its service registration have been added. Remaining considerations from the original plan include production-scale streaming, a redirect policy that handles media redirects safely, and broader `MatrixClientFactory` discovery validation with only one provider on the classpath.

The initial implementation is therefore present, but those follow-ups should be resolved before claiming full production readiness for large media transfers and redirected downloads.

## Transport resource lifecycle

The HTTP transport SPI extends `AutoCloseable` and provides a no-op default `close()` for implementations that own no closeable resources. An implementation that owns resources, such as the default JDK `HttpClient`, closes them in its override. When constructed with an injected client, the transport owns that client and closes it when closed; callers who need a client to outlive the transport should supply a separate instance.

`MatrixClient` also extends `AutoCloseable`. A client built with a transport selected automatically through `ServiceLoader` owns that transport and closes it from `MatrixClient.close()`. A transport supplied explicitly through `MatrixClientFactory.transport(...)` remains caller-owned, so closing the `MatrixClient` does not close it. Use try-with-resources around the `MatrixClient` to deterministically release automatically discovered transport resources. The authentication-refresh transport decorator forwards `close()` to its delegate.

This lifecycle rule applies to all transport providers. Each provider should close resources it owns, while `MatrixClient` applies ownership according to whether the factory discovered the provider or received it explicitly. Closing a client does not imply that concurrent operations have completed; applications should stop issuing requests and await outstanding asynchronous operations before closing.
