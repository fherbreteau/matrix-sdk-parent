# Code review: `matrix-http-apache5`

Scope: Apache HttpClient 5 provider against the `matrix-core` `Transport` SPI and the accepted [transport lifecycle contract](../architecture/transport-resource-lifecycle.md).

## Findings

### 1. The provider never closes its owned Apache client

- **Location:** [Apache5HttpTransport.java:46](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-http-apache5/src/main/java/io/github/fherbreteau/matrix_client/http/apache5/Apache5HttpTransport.java:46), [Apache5HttpTransport.java:59](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-http-apache5/src/main/java/io/github/fherbreteau/matrix_client/http/apache5/Apache5HttpTransport.java:59)
- **Category:** Memory consumption
- **Severity:** Major
- **Scenario:** A provider is discovered by `ServiceLoader` and the owning client is closed. The provider inherits `Transport.close()`'s no-op, leaving its connection pool and other client resources open; repeated client lifecycles can retain threads/sockets.
- **Fix direction:** Override `close()` and close the `CloseableHttpClient` per the accepted lifecycle architecture. Clarify that the injected client is transferred to the transport lifecycle, matching the architecture's ownership decision.

### 2. The asynchronous operation blocks the shared common pool

- **Location:** [Apache5HttpTransport.java:82](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-http-apache5/src/main/java/io/github/fherbreteau/matrix_client/http/apache5/Apache5HttpTransport.java:82)
- **Category:** Performance
- **Severity:** Major
- **Scenario:** Concurrent long-polling `/sync` calls or slow homeserver requests occupy `ForkJoinPool.commonPool()` workers while performing blocking Apache calls. Unrelated CompletableFuture work in the same JVM can stall when the pool is saturated; cancelling the returned future also does not cancel the blocking HTTP request.
- **Fix direction:** Use Apache's asynchronous client API and connect cancellation to its request handle, or use an explicitly managed executor with a documented lifecycle and bounded resource policy.

### 3. Matrix media bodies are fully buffered and then copied

- **Location:** [Apache5HttpTransport.java:68](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-http-apache5/src/main/java/io/github/fherbreteau/matrix_client/http/apache5/Apache5HttpTransport.java:68), [Apache5HttpTransport.java:73](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-http-apache5/src/main/java/io/github/fherbreteau/matrix_client/http/apache5/Apache5HttpTransport.java:73)
- **Category:** Memory consumption
- **Severity:** Major
- **Scenario:** A media download returns a large body. `EntityUtils.toByteArray` buffers the whole entity and `Response` defensively copies it, causing multiple payload-sized allocations and possible heap exhaustion.
- **Reference:** [Matrix v1.19 media download](https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1mediadownloadservernamemediaid).
- **Fix direction:** Add a streaming or file-backed response capability to the transport contract and use Apache's streaming entity handling. Until then, avoid unnecessary intermediate copies where the contract permits.

### 4. Responses declared with a non-UTF-8 charset are decoded as UTF-8

- **Location:** [Apache5HttpTransport.java:72](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-http-apache5/src/main/java/io/github/fherbreteau/matrix_client/http/apache5/Apache5HttpTransport.java:72)
- **Category:** Future compatibility
- **Severity:** Minor
- **Scenario:** A textual response outside Matrix JSON declares a charset other than UTF-8. The string body is corrupted even though the raw bytes are available. Matrix JSON itself is UTF-8, but `Transport` is generic HTTP.
- **Reference:** [Matrix v1.19 Client-Server API standards](https://spec.matrix.org/v1.19/client-server-api/#api-standards) (JSON encoding is UTF-8); the concern is other textual media types.
- **Fix direction:** Decode non-JSON text using a valid declared charset while retaining UTF-8 for Matrix JSON, or document that callers must use `binaryBody` for other encodings.

## Validation

`./mvnw -B -ntp -pl matrix-http-jdk,matrix-http-apache5,matrix-http-okhttp -am compile javadoc:javadoc` completed successfully with zero Javadoc warnings.
