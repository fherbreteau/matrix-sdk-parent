# testing-and-conformance Specification

## Purpose

Defines the project's shared validation approach for SDK behavior and interchangeable provider implementations.

## Requirements

### Requirement: Provider implementations are validated against shared contracts
Partially implemented: `matrix-tck` MUST provide shared provider contract validation. It contains reusable JSON codec contract tests and a model JSON corpus test, with concrete test classes for Gson, Jackson 2, Jackson 3, and JSON-B. It does not currently provide shared HTTP transport contracts, and its existence does not establish that every provider or contract is covered.

#### Scenario: A JSON codec is exercised by a TCK contract
- **WHEN** one of the concrete codec contract tests is run
- **THEN** the applicable shared JSON behavior is checked for that codec

#### Scenario: An HTTP transport provider is selected
- **WHEN** a provider is expected to have shared TCK validation
- **THEN** no common HTTP transport contract is currently available in `matrix-tck`

### Requirement: The project validates changes at multiple levels
Implemented with bounded coverage: The project MUST validate changes at unit and integration levels. Module unit tests and a Testcontainers-backed Synapse extension support selected endpoint integration tests; the Synapse compatibility matrix records coverage limits. These do not establish exhaustive protocol conformance or full coverage of every supported homeserver version. The current matrix notes that v1.18 and v1.19 are not yet testable with Synapse because no release advertises them.

#### Scenario: A module's tests are run
- **WHEN** the module test suite is executed
- **THEN** its configured unit and contract tests validate the covered behavior

#### Scenario: A configured Synapse integration test starts
- **WHEN** Testcontainers is available and an integration test requests a configured Synapse server
- **THEN** the SDK can be exercised against that server's real Client-Server API behavior

#### Scenario: A supported specification version has no matching Synapse release
- **WHEN** the compatibility matrix has no Synapse release advertising that version
- **THEN** the current Synapse tests cannot establish behavior against that version
