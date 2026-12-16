# Code review: `matrix-http-jdk`

Scope: JDK `HttpClient` provider and its behavior against the `matrix-core` `Transport` SPI and accepted [transport lifecycle contract](../architecture/transport-resource-lifecycle.md).

## Findings

### 1. Redirect responses for media downloads are returned without following them

- **Location:** [JdkHttpTransport.java:45](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-http-jdk/src/main/java/io/github/fherbreteau/matrix_client/http/jdk/JdkHttpTransport.java:45)
- **Category:** Matrix specification
- **Severity:** Major
- **Scenario:** A media download or thumbnail endpoint responds with a redirect, as permitted by the Matrix media API. The default client uses `Redirect.NEVER`, so callers receive the 3xx response and no media bytes unless they implement redirect handling themselves.
- **Reference:** [Matrix v1.19 media download](https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1mediadownloadservernamemediaid).
- **Fix direction:** Add explicit safe redirect handling for media transfers. Ensure authorization headers cannot leak across authorities; expose a controlled policy if generic redirects are unsafe.

### 2. Every response is buffered fully in memory, including media bodies

- **Location:** [JdkHttpTransport.java:62](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-http-jdk/src/main/java/io/github/fherbreteau/matrix_client/http/jdk/JdkHttpTransport.java:62), [JdkHttpTransport.java:75](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-http-jdk/src/main/java/io/github/fherbreteau/matrix_client/http/jdk/JdkHttpTransport.java:75)
- **Category:** Memory consumption
- **Severity:** Major
- **Scenario:** A client downloads a large media file; `BodyHandlers.ofByteArray()` retains the full body, and the SPI response then defensively copies it. Peak memory can contain several full-size copies, risking excessive heap use or `OutOfMemoryError`.
- **Reference:** [Matrix media download](https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1mediadownloadservernamemediaid).
- **Fix direction:** Extend the transport/response SPI with streaming or file-backed bodies and use a streaming body handler. Until then, document a maximum supported payload size or avoid additional copies where the contract permits.

### 3. Text responses with a declared charset other than UTF-8 are decoded as UTF-8

- **Location:** [JdkHttpTransport.java:125](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-http-jdk/src/main/java/io/github/fherbreteau/matrix_client/http/jdk/JdkHttpTransport.java:125), [JdkHttpTransport.java:160](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-http-jdk/src/main/java/io/github/fherbreteau/matrix_client/http/jdk/JdkHttpTransport.java:160)
- **Category:** Future compatibility
- **Severity:** Minor
- **Scenario:** A non-Matrix endpoint or homeserver response declares another charset. The codec-facing string body is mojibake, even though the raw bytes remain present. Matrix JSON is UTF-8, but the transport SPI is generic HTTP.
- **Reference:** [Matrix Client-Server API JSON encoding](https://spec.matrix.org/v1.19/client-server-api/#api-standards) requires UTF-8 for Matrix JSON; this issue applies to other textual content supported by the generic transport.
- **Fix direction:** Parse a valid response charset for non-JSON text, and keep Matrix JSON decoding fixed to UTF-8. Alternatively document that `body` is always UTF-8-decoded and direct callers to `binaryBody` for other encodings.

### 4. Asynchronous cancellation may not propagate to the underlying request

- **Location:** [JdkHttpTransport.java:75](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-http-jdk/src/main/java/io/github/fherbreteau/matrix_client/http/jdk/JdkHttpTransport.java:75), [JdkHttpTransport.java:77](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-http-jdk/src/main/java/io/github/fherbreteau/matrix_client/http/jdk/JdkHttpTransport.java:77)
- **Category:** Future compatibility
- **Severity:** Minor
- **Scenario:** A caller cancels the dependent future created by `thenApply(...).exceptionally(...)`. The JDK contract does not guarantee that cancelling this dependent future cancels the original `sendAsync` future, so the network request may continue and buffer the full response.
- **Fix direction:** Explicitly connect cancellation of the returned future to cancellation of the underlying JDK future, or return a custom future that propagates cancellation and document that guarantee.

### 5. Empty response bodies are always normalized to an empty binary array

- **Location:** [JdkHttpTransport.java:123](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-http-jdk/src/main/java/io/github/fherbreteau/matrix_client/http/jdk/JdkHttpTransport.java:123)
- **Category:** Future compatibility
- **Severity:** Minor
- **Scenario:** A 204 or other empty response is represented with `binaryBody = byte[0]` instead of `null`, making “no body” indistinguishable from an explicitly present zero-length binary body to callers using the SPI's nullable representation.
- **Fix direction:** Preserve absence as `null` where the response handler can distinguish no body from an empty body; otherwise document the normalization in the transport contract and test it across implementations.
