## ADDED Requirements

### Requirement: Internal test modules are not published
The release build SHALL NOT include `matrix-test` or `matrix-tck` in the Maven Central publication.

#### Scenario: Release bundle is built
- **WHEN** the project is deployed with the `release` profile
- **THEN** the publication bundle contains no `matrix-test` or `matrix-tck` artifact
- **AND** it contains the parent POM, the model, the core, the HTTP transports and the JSON codecs
