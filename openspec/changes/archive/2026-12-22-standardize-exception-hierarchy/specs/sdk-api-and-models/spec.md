# Spec Delta

## ADDED Requirements

### Requirement: SDK exceptions expose stable codes and response status at the correct hierarchy level
Every SDK failure MUST be catchable as a `MatrixException` with a code and message; only exceptions representing homeserver HTTP error responses expose an HTTP status through `ResponseMatrixException`.

#### Scenario: Application handles a local SDK failure
- **WHEN** a transport, codec, or locally detected SDK failure is thrown
- **THEN** it is a `MatrixException` with an SDK code and no HTTP status

#### Scenario: Application handles a homeserver error response
- **WHEN** the homeserver returns an error response
- **THEN** core throws a `ResponseMatrixException` subtype carrying the HTTP status and response Matrix code when present

### Requirement: Exception names use the MatrixException suffix
Public SDK exceptions MUST use names ending in `MatrixException`.

#### Scenario: Application references a UIA exception
- **WHEN** a public UIA-required exception is exposed
- **THEN** its name follows the `*MatrixException` convention and retains the response status through the response exception hierarchy
