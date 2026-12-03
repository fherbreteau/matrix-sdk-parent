# Code review: `matrix-core`

Scope: core public API, HTTP/JSON SPI use, authentication, response mapping, and endpoint execution. Findings are limited to thread safety, performance, Matrix protocol compliance, future compatibility, memory use, and non-English repository content.

## Findings

### 1. `Retry-After` delta-seconds conversion can overflow

- **Location:** [ErrorHandler.java:104](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-core/src/main/java/io/github/fherbreteau/matrix_client/core/internal/ErrorHandler.java:104), [ErrorHandler.java:106](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-core/src/main/java/io/github/fherbreteau/matrix_client/core/internal/ErrorHandler.java:106)
- **Category:** Matrix specification
- **Severity:** Major
- **Scenario:** A server returns a large but syntactically valid numeric `Retry-After`. `Long.parseLong(value) * 1000L` can overflow to a negative delay, causing retry logic to run earlier than requested or immediately.
- **Reference:** [Matrix rate limiting](https://spec.matrix.org/v1.19/client-server-api/#rate-limiting); HTTP `Retry-After` is also supported by that section.
- **Fix direction:** Use checked/saturating conversion, and validate the resulting delay before exposing it in the rate-limit exception. Test upper-bound and overflow values.

### 2. Generic codec fallback is deliberately unsupported for existing providers

- **Location:** [JsonCodec.java:33](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-core/src/main/java/io/github/fherbreteau/matrix_client/core/codec/JsonCodec.java:33), [JsonCodec.java:39](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-core/src/main/java/io/github/fherbreteau/matrix_client/core/codec/JsonCodec.java:39)
- **Category:** Future compatibility
- **Severity:** Major
- **Scenario:** A core method calls `deserialize` with a parameterized `TypeRef` while an application supplies an older `JsonCodec` provider that implements only the `Class<T>` overload. The default method throws `UnsupportedOperationException`; the provider remains binary-compatible but that operation is unavailable.
- **Fix direction:** Document this runtime requirement prominently and ensure core only uses parameterized targets where all supported providers implement the overload. Keep typed decoding in the shared TCK and do not add an erasing fallback.

### 3. Error handler contains non-English comments

- **Location:** [ErrorHandler.java:104](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-core/src/main/java/io/github/fherbreteau/matrix_client/core/internal/ErrorHandler.java:104), [ErrorHandler.java:109](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-core/src/main/java/io/github/fherbreteau/matrix_client/core/internal/ErrorHandler.java:109), [ErrorHandler.java:113](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-core/src/main/java/io/github/fherbreteau/matrix_client/core/internal/ErrorHandler.java:113)
- **Category:** Non-English content
- **Severity:** Minor
- **Scenario:** The comments are in French despite the repository's English-only constraint, making the implementation inconsistent with the project’s published source-language policy.
- **Fix direction:** Translate the comments to English without changing behavior.

### 4. API async coverage is incomplete relative to the accepted design

- **Location:** [Synchronizer.java:48](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-core/src/main/java/io/github/fherbreteau/matrix_client/core/Synchronizer.java:48)
- **Category:** Future compatibility
- **Severity:** Minor
- **Scenario:** `/sync` has an asynchronous call, but the rest of the management API exposes synchronous methods only and there is no background sync loop, cancellation lifecycle, or flow publisher. Applications cannot use the planned SDK-level asynchronous API uniformly.
- **Reference:** N/A (accepted API architecture, not a Matrix protocol violation).
- **Fix direction:** Treat this as a tracked architecture gap: design shared endpoint operations and asynchronous wrappers before freezing the public API, rather than adding per-method ad hoc futures.
