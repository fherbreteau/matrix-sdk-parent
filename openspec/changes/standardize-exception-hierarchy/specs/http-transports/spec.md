# Spec Delta

## ADDED Requirements

### Requirement: HTTP transports return HTTP error responses and reserve exceptions for communication failures
An HTTP transport MUST return received HTTP responses regardless of status and MUST throw a transport exception only when communication with the server fails.

#### Scenario: Server returns an HTTP error response
- **WHEN** the server returns an HTTP 4xx or 5xx response
- **THEN** the transport returns its status, headers, and body to core for Matrix error mapping

#### Scenario: Network communication fails
- **WHEN** the transport cannot communicate with the server due to I/O, connection, or timeout failure
- **THEN** it throws a `TransportMatrixException` with an SDK transport code
