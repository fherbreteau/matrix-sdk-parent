# Spec Delta

## ADDED Requirements

### Requirement: Server compatibility behavior is tested against advertised versions
The project MUST provide integration tests that derive server-version behavior from the homeserver's `/versions` response and record when no reference image covers a target specification version.

#### Scenario: Compatibility integration test starts a reference homeserver
- **WHEN** a compatibility test starts a configured reference server
- **THEN** it reads the server's advertised versions and validates applicable version-aware behavior

#### Scenario: No reference server advertises a target version
- **WHEN** the compatibility matrix has no image advertising the target version
- **THEN** the limitation is documented and the test does not claim coverage for that version
