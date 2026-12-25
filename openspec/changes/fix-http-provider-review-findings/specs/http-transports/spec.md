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

### Requirement: Redirect handling protects credentials across authorities
All supported transport providers MUST follow the redirects of media downloads and thumbnails without forwarding authorization credentials to a different origin, MUST NOT follow a redirect from `https` to `http`, and MUST return any other redirect to the caller. An injected HTTP client configured to follow redirects itself applies its own rules.

#### Scenario: Media response redirects within the same authority
- **WHEN** a media download or thumbnail response redirects to another resource on the same origin
- **THEN** the transport follows the redirect and keeps the credentials

#### Scenario: Media response redirects to a different authority
- **WHEN** a media download or thumbnail response redirects to a different origin
- **THEN** the transport follows the redirect without the authorization credentials

#### Scenario: Another response redirects
- **WHEN** a response outside the media download and thumbnail endpoints is a redirect, such as `/login/sso/redirect`
- **THEN** the transport returns it to the caller

### Requirement: Large response bodies have bounded-memory consumption
The transport API MUST offer an additive streaming path for media uploads and downloads that avoids full-body in-memory copies, while retaining the buffered request and response APIs for small bodies. All supported providers MUST implement it. Streams are owned and closed by the caller; cancellation MUST interrupt the local transfer and release transport resources where supported.

#### Scenario: Caller consumes a large media response
- **WHEN** a caller uses the streaming response API for a large media body
- **THEN** the response is consumed incrementally and the caller closes the returned stream

#### Scenario: Caller uploads a media stream
- **WHEN** a caller provides an `InputStream` as a streaming upload body
- **THEN** the transport consumes it once without buffering the complete body and does not close the caller-owned stream

#### Scenario: Caller cancels a streaming transfer
- **WHEN** a caller cancels an active streaming upload or download
- **THEN** the transport requests local transfer cancellation and releases its resources where supported

### Requirement: Text body character decoding follows an explicit charset policy
Transports MUST decode Matrix JSON as UTF-8 and MUST decode other textual response bodies using a valid declared charset, falling back to UTF-8 if the charset is absent or invalid.

#### Scenario: Non-UTF-8 textual response
- **WHEN** a non-JSON textual response declares a valid supported charset
- **THEN** the transport decodes its text body using that charset while preserving raw bytes

#### Scenario: Text response has no valid declared charset
- **WHEN** a non-JSON textual response has no charset or declares an invalid charset
- **THEN** the transport decodes its text body as UTF-8 while preserving raw bytes

### Requirement: Asynchronous request cancellation reaches the active request
All supported transport providers MUST perform asynchronous requests without blocking a shared common-pool worker on synchronous network I/O, and MUST propagate caller cancellation to the active underlying request, including a followed redirect, when cancellation is supported.

#### Scenario: Caller cancels an in-flight asynchronous request
- **WHEN** a caller cancels the returned future before the response completes
- **THEN** cancellation is requested for the underlying network operation and the result does not continue to be fully buffered unnecessarily

#### Scenario: Apache asynchronous request is in flight
- **WHEN** a caller starts a buffered asynchronous request through an Apache transport holding an asynchronous client
- **THEN** network I/O proceeds through that non-blocking client rather than `CompletableFuture` common-pool blocking work

#### Scenario: Apache transport holds only a classic client
- **WHEN** a caller starts an asynchronous request through an Apache transport built from a `CloseableHttpClient` alone
- **THEN** the request runs with that client on a transport-owned virtual thread and cancellation aborts it

## ADDED Requirements

### Requirement: Supported transport providers pass shared streaming conformance tests
The shared transport conformance suite MUST verify additive streaming behavior, caller ownership, resource release, and cancellation for every provider that advertises streaming support.

#### Scenario: Provider runs streaming transport contract tests
- **WHEN** a transport provider advertises streaming request/response support
- **THEN** the shared suite verifies incremental consumption, caller close ownership, cancellation cleanup, and preservation of existing buffered behavior
