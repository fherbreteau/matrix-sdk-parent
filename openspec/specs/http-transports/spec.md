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
