# http-transports Specification

## Purpose

Defines interchangeable HTTP transports used by the Matrix client to communicate with homeservers while preserving consistent request and resource-lifecycle behavior.

## Requirements

### Requirement: HTTP transports implement the shared transport contract
Implemented: The SDK MUST provide JDK HttpClient, OkHttp, and Apache HttpClient 5 providers that implement the core transport SPI and are discoverable through ServiceLoader.

#### Scenario: Client sends a request through an installed transport
- **WHEN** an application builds the SDK with one supported HTTP provider installed
- **THEN** Matrix client requests are executed through that provider

#### Scenario: Several transports are installed
- **WHEN** more than one compatible HTTP provider is available
- **THEN** the application can select the intended provider explicitly

### Requirement: Client and transport resources follow ownership-aware close behavior
Partially implemented: the core SPI and factory distinguish SDK-discovered transports from explicitly injected transports. The SDK MUST close resources for a discovered provider when its client is closed. All three providers close resources created by their no-argument constructors when closed; explicitly injected clients are treated differently by their providers, as described in the lifecycle scenarios.

#### Scenario: Client owns a discovered JDK transport
- **WHEN** an application closes a client built with the discovered JDK transport
- **THEN** the transport closes its owned `HttpClient`

#### Scenario: Client owns a discovered Apache transport
- **WHEN** an application closes a client built with the discovered Apache transport
- **THEN** the transport closes its owned `CloseableHttpClient`

#### Scenario: Client owns a discovered OkHttp transport
- **WHEN** an application closes a client built with the discovered OkHttp transport
- **THEN** the transport closes its owned `OkHttpClient`

#### Scenario: Application supplies an externally owned JDK transport
- **WHEN** an application closes a client configured with an explicitly injected `JdkHttpTransport`
- **THEN** the client leaves the transport open, although explicitly calling `JdkHttpTransport.close()` closes its `HttpClient`

#### Scenario: Application supplies an externally owned OkHttp transport
- **WHEN** an application closes a client configured with an explicitly injected `OkHttpTransport`
- **THEN** the client leaves the transport open, and closing the transport does not shut down its injected `OkHttpClient`

#### Scenario: Application supplies an externally owned Apache transport
- **WHEN** an application closes a client configured with an explicitly injected `Apache5HttpTransport`
- **THEN** the client leaves the transport open, and closing the transport does not close its injected `CloseableHttpClient`

### Requirement: HTTP transports return HTTP error responses and reserve exceptions for communication failures
An HTTP transport MUST return received HTTP responses regardless of status and MUST throw a transport exception only when communication with the server fails.

#### Scenario: Server returns an HTTP error response
- **WHEN** the server returns an HTTP 4xx or 5xx response
- **THEN** the transport returns its status, headers, and body to core for Matrix error mapping

#### Scenario: Network communication fails
- **WHEN** the transport cannot communicate with the server due to I/O, connection, or timeout failure
- **THEN** it throws a `TransportMatrixException` with an SDK transport code

### Requirement: Redirect handling protects credentials across authorities
Implemented: The JDK HTTP transport MUST handle redirects permitted for media responses without forwarding authorization credentials to a different authority unless the caller explicitly authorizes that behavior. This requirement does not cover the OkHttp and Apache HttpClient 5 transports, which return the redirect response to the caller.

#### Scenario: Media response redirects within the same authority
- **WHEN** a media response received by the JDK transport redirects to another resource on the same authority
- **THEN** the transport follows the redirect according to its configured safe policy

#### Scenario: Media response redirects to a different authority
- **WHEN** a media response received by the JDK transport redirects to a different authority
- **THEN** the transport does not forward authorization credentials to that authority by default

### Requirement: Large response bodies have bounded-memory consumption
Partially implemented (JDK transport only): The transport contract MUST provide a way to consume large response bodies without requiring multiple full-body in-memory copies.

#### Scenario: Caller consumes a large media response
- **WHEN** a caller requests a large media response using the supported streaming or file-backed mode
- **THEN** the transport makes the body available without buffering and duplicating the entire payload in memory

### Requirement: Text body character decoding follows an explicit charset policy
Implemented: The transport MUST decode Matrix JSON as UTF-8 and MUST apply its documented charset policy to other textual response bodies.

#### Scenario: Non-UTF-8 textual response
- **WHEN** a non-JSON textual response declares a valid supported charset
- **THEN** the text body is decoded using that charset while raw bytes remain available

### Requirement: Asynchronous request cancellation reaches the active request
Partially implemented (JDK and OkHttp transports; not Apache HttpClient 5): The transport MUST propagate cancellation of its returned asynchronous operation to the active underlying request when cancellation is supported.

#### Scenario: Caller cancels an in-flight asynchronous request
- **WHEN** a caller cancels the returned future before the response completes
- **THEN** cancellation is requested for the underlying network operation and the result does not continue to be fully buffered unnecessarily

### Requirement: Empty response body presence is represented consistently
Implemented: The transport contract MUST distinguish an absent response body from a present zero-length binary body when the underlying response handler can distinguish them, or document a uniform normalization when it cannot.

#### Scenario: Response has no body
- **WHEN** the response has no body
- **THEN** the transport represents absence according to the shared nullable body contract

#### Scenario: Response contains a zero-length binary body
- **WHEN** the response contains an explicitly present empty binary body
- **THEN** the transport preserves that distinction where the response API exposes it
