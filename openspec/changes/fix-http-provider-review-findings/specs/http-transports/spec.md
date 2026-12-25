# Spec Delta

## MODIFIED Requirements

### Requirement: Client and transport resources follow ownership-aware close behavior
The SDK MUST close a transport selected through service discovery when its client is closed, and MUST leave an explicitly injected transport open when its client is closed. Every transport MUST close the underlying HTTP client supplied to or created by its constructor when `Transport.close()` is called; constructor injection transfers ownership of that HTTP client to the transport.

#### Scenario: Client owns a discovered JDK transport
- **WHEN** an application closes a client built with the discovered JDK transport
- **THEN** the transport closes its owned `HttpClient`

#### Scenario: Client owns a discovered Apache transport
- **WHEN** an application closes a client built with the discovered Apache transport
- **THEN** the transport closes its owned `CloseableHttpClient`

#### Scenario: Client owns a discovered OkHttp transport
- **WHEN** an application closes a client built with the discovered OkHttp transport
- **THEN** the transport closes its owned `OkHttpClient`, dispatcher executor, and connection-pool resources

#### Scenario: Application supplies an externally owned JDK transport
- **WHEN** an application closes a client configured with an explicitly injected `JdkHttpTransport`
- **THEN** the client leaves the transport open, but explicitly closing the transport closes its constructor-injected `HttpClient`

#### Scenario: Application supplies an externally owned OkHttp transport
- **WHEN** an application closes a client configured with an explicitly injected `OkHttpTransport`
- **THEN** the client leaves the transport open, but explicitly closing the transport closes its constructor-injected `OkHttpClient`

#### Scenario: Application supplies an externally owned Apache transport
- **WHEN** an application closes a client configured with an explicitly injected `Apache5HttpTransport`
- **THEN** the client leaves the transport open, but explicitly closing the transport closes its constructor-injected `CloseableHttpClient`

## ADDED Requirements

### Requirement: HTTP transports provide non-blocking asynchronous execution with cancellation
All supported transport providers MUST perform asynchronous requests without blocking a shared common-pool worker on synchronous network I/O, and MUST propagate caller cancellation to the active request when the client library supports cancellation.

#### Scenario: Apache asynchronous request is in flight
- **WHEN** a caller starts a buffered asynchronous request through an Apache transport holding an asynchronous client
- **THEN** network I/O proceeds through that non-blocking client rather than `CompletableFuture` common-pool blocking work

#### Scenario: Apache transport holds only a classic client
- **WHEN** a caller starts an asynchronous request through an Apache transport built from a `CloseableHttpClient` alone
- **THEN** the request runs with that client on a transport-owned virtual thread and cancellation aborts it

#### Scenario: Caller cancels an asynchronous request
- **WHEN** a caller cancels an in-flight asynchronous transport future
- **THEN** the provider requests cancellation of the underlying request handle where supported

### Requirement: HTTP transports offer additive streaming for media bodies
The transport API MUST offer an additive streaming path for media uploads and downloads while retaining the existing buffered request and response APIs for small bodies. Streams are owned and closed by the caller; cancellation MUST interrupt local transfer and release transport resources where supported.

#### Scenario: Caller downloads a large media response
- **WHEN** a caller uses the streaming response API for a large media body
- **THEN** the response is consumed incrementally and the caller closes the returned stream

#### Scenario: Caller uploads a media stream
- **WHEN** a caller provides an `InputStream` as a streaming upload body
- **THEN** the transport consumes it once without buffering the complete body and does not close the caller-owned stream

#### Scenario: Caller cancels a streaming transfer
- **WHEN** a caller cancels an active streaming upload or download
- **THEN** the transport requests local transfer cancellation and releases its resources where supported

### Requirement: Textual response decoding follows a shared charset policy
Transports MUST decode Matrix JSON as UTF-8 and MUST decode other textual response bodies using a valid declared charset, falling back to UTF-8 if the charset is absent or invalid.

#### Scenario: Text response declares a valid non-UTF-8 charset
- **WHEN** a non-JSON textual response declares a valid charset
- **THEN** the transport decodes its text body using that charset while preserving raw bytes

#### Scenario: Text response has no valid declared charset
- **WHEN** a non-JSON textual response has no charset or declares an invalid charset
- **THEN** the transport decodes its text body as UTF-8 while preserving raw bytes

### Requirement: Supported transport providers pass shared streaming conformance tests
The shared transport conformance suite MUST verify additive streaming behavior, caller ownership, resource release, and cancellation for every provider that advertises streaming support.

#### Scenario: Provider runs streaming transport contract tests
- **WHEN** a transport provider advertises streaming request/response support
- **THEN** the shared suite verifies incremental consumption, caller close ownership, cancellation cleanup, and preservation of existing buffered behavior
