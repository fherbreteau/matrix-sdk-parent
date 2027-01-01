# Spec Delta

## ADDED Requirements

### Requirement: Asynchronous variants cover operations with one result
The SDK SHALL provide a `CompletableFuture` variant of every management operation that calls the homeserver and completes with one result, with the same checks and errors. Page streams, authentication flows, the send queue and the sync loop are not such operations. An operation added later MUST come with its variant.

#### Scenario: A new operation has no variant
- **WHEN** an operation with one result is added without its asynchronous variant
- **THEN** the build fails

## MODIFIED Requirements

### Requirement: Blocking management operations and asynchronous sync are exposed
Implemented: Matrix endpoint management operations SHALL generally be blocking. `Synchronizer` provides a blocking single-call sync and a `CompletableFuture` single-call sync; the transport SPI also exposes asynchronous execution.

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
- **WHEN** an operation is a page stream or a flow, or makes no homeserver call
- **THEN** it remains available through its blocking API

#### Scenario: Application cancels
- **WHEN** the application cancels the returned future
- **THEN** cancellation is requested for the request in flight
