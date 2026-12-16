# Code review: `matrix-http-okhttp`

Scope: OkHttp provider against the `matrix-core` `Transport` SPI and the accepted [transport lifecycle contract](../architecture/transport-resource-lifecycle.md).

## Findings

### 1. The provider never releases its owned connection pool and dispatcher

- **Location:** [OkHttpTransport.java:43](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-http-okhttp/src/main/java/io/github/fherbreteau/matrix_client/http/okhttp/OkHttpTransport.java:43), [OkHttpTransport.java:56](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-http-okhttp/src/main/java/io/github/fherbreteau/matrix_client/http/okhttp/OkHttpTransport.java:56)
- **Category:** Memory consumption
- **Severity:** Major
- **Scenario:** A provider is discovered through `ServiceLoader`; closing its owning Matrix client calls the inherited no-op `Transport.close()`. OkHttp's dispatcher executor and connection pool are left alive, and repeated client lifecycles can retain threads and sockets.
- **Fix direction:** Override `close()` and release owned OkHttp resources according to the accepted lifecycle architecture, including dispatcher executor and connection pool. State clearly how externally supplied clients are owned, in line with the architecture's transfer-of-ownership rule.

### 2. Matrix media bodies are fully buffered and then copied

- **Location:** [OkHttpTransport.java:138](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-http-okhttp/src/main/java/io/github/fherbreteau/matrix_client/http/okhttp/OkHttpTransport.java:138), [OkHttpTransport.java:149](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-http-okhttp/src/main/java/io/github/fherbreteau/matrix_client/http/okhttp/OkHttpTransport.java:149)
- **Category:** Memory consumption
- **Severity:** Major
- **Scenario:** A media download returns a large body. `ResponseBody.bytes()` loads the entire entity into memory and `Response` defensively copies the array, so peak memory holds multiple payload-sized allocations and may exhaust the heap.
- **Reference:** [Matrix v1.19 media download](https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1mediadownloadservernamemediaid).
- **Fix direction:** Add streaming or file-backed response support to the transport SPI and consume the OkHttp body incrementally. Until then, avoid unnecessary intermediate copies where the contract permits.

### 3. Responses declared with a non-UTF-8 charset are decoded as UTF-8

- **Location:** [OkHttpTransport.java:148](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-http-okhttp/src/main/java/io/github/fherbreteau/matrix_client/http/okhttp/OkHttpTransport.java:148)
- **Category:** Future compatibility
- **Severity:** Minor
- **Scenario:** A textual response outside Matrix JSON declares a charset other than UTF-8. The returned string body is corrupted although the raw bytes remain available. Matrix JSON itself is UTF-8, but the transport SPI is generic HTTP.
- **Reference:** [Matrix v1.19 Client-Server API standards](https://spec.matrix.org/v1.19/client-server-api/#api-standards) (JSON encoding is UTF-8); this concern applies to other textual media types.
- **Fix direction:** Decode non-JSON text using a valid declared charset while retaining UTF-8 for Matrix JSON, or document that callers must use `binaryBody` for other encodings.

## Validation

`./mvnw -B -ntp -pl matrix-http-jdk,matrix-http-apache5,matrix-http-okhttp -am compile javadoc:javadoc` completed successfully with zero Javadoc warnings.
