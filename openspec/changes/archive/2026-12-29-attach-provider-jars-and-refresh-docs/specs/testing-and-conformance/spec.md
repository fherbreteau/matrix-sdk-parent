## ADDED Requirements

### Requirement: GitHub releases attach the jars of the published modules
The release workflow SHALL attach the main, source and Javadoc jars of `matrix-model`, `matrix-core`, the HTTP transports and the JSON codecs to the GitHub release, and no jar of `matrix-test` or `matrix-tck`.

#### Scenario: A release tag is published
- **WHEN** the release workflow creates the GitHub release
- **THEN** its assets hold the three jars of each published jar module
- **AND** none of `matrix-test` or `matrix-tck`

## MODIFIED Requirements

### Requirement: Provider implementations are validated against shared contracts
Partially implemented: `matrix-tck` MUST provide shared provider contract validation. It contains JSON codec contract tests and a model JSON corpus test, with concrete test classes for Gson, Jackson 2, Jackson 3, and JSON-B, and HTTP transport contract tests (buffered, streaming, and redirect behavior) with concrete test classes for the JDK, OkHttp, and Apache HttpClient 5 transports. The existence of these contracts does not establish that every behavior is covered.

#### Scenario: A JSON codec is exercised by a TCK contract
- **WHEN** one of the concrete codec contract tests is run
- **THEN** the applicable shared JSON behavior is checked for that codec

#### Scenario: An HTTP transport provider is selected
- **WHEN** one of the concrete transport contract tests is run
- **THEN** the applicable shared HTTP behavior is checked for that transport
