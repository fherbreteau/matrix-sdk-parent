# Spec Delta

## MODIFIED Requirements

### Requirement: Provider implementations are validated against shared contracts
Implemented: `matrix-tck` MUST provide shared provider contract validation. It contains JSON codec contract tests and a model JSON corpus test, with concrete test classes for Gson, Jackson 2, Jackson 3, and JSON-B, and HTTP transport contract tests (buffered, streaming, and redirect behavior) with concrete test classes for the JDK, OkHttp, and Apache HttpClient 5 transports. Every requirement of the transport and codec specifications MUST be traced to a shared test or to a recorded reason.

#### Scenario: A JSON codec is exercised by a TCK contract
- **WHEN** one of the concrete codec contract tests is run
- **THEN** the applicable shared JSON behavior is checked for that codec

#### Scenario: An HTTP transport provider is selected
- **WHEN** one of the concrete transport contract tests is run
- **THEN** the applicable shared HTTP behavior is checked for that transport

#### Scenario: A transport requirement is checked
- **WHEN** the transport contracts run
- **THEN** request method, headers and body, error statuses, communication failures, asynchronous cancellation and concurrent use are verified for every provider
