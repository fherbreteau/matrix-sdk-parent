# Spec Delta

## MODIFIED Requirements

### Requirement: Blocking management operations and asynchronous sync are exposed
Implemented: Matrix endpoint management operations SHALL generally be blocking. `Synchronizer` provides a blocking single-call sync and a `CompletableFuture` single-call sync; the transport SPI also exposes asynchronous execution. The SDK SHALL also provide a `CompletableFuture` variant of every management operation that calls the homeserver, with the same checks and errors.

#### Scenario: Application invokes asynchronous sync
- **WHEN** an application invokes the asynchronous single-call sync operation
- **THEN** its completion is exposed as a JDK `CompletableFuture`

#### Scenario: Application invokes an asynchronous management operation
- **WHEN** the application calls the asynchronous variant of an operation
- **THEN** the call returns without waiting for the network and the future completes with the result of the blocking form

#### Scenario: Asynchronous operation fails
- **WHEN** the homeserver answers with an error or a local check refuses the operation
- **THEN** the future completes exceptionally with the same exception type as the blocking form

#### Scenario: Application invokes an operation without an asynchronous API
- **WHEN** an operation makes no homeserver call and has no asynchronous variant
- **THEN** it remains available through its blocking API

#### Scenario: Application cancels
- **WHEN** the application cancels the returned future
- **THEN** cancellation is requested for the request in flight
