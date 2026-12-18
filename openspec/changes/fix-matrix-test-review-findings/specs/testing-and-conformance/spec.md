# Spec Delta

## ADDED Requirements

### Requirement: Shared test-server registry coordinates acquisition and shutdown
The shared test-server registry MUST ensure that acquisition and registry shutdown cannot race such that a caller receives a stopped server or a server is removed without being closed.

#### Scenario: Server acquisition overlaps registry shutdown
- **WHEN** a test acquires a server while launcher cleanup begins
- **THEN** acquisition either completes before shutdown and returns a live server, or is rejected after shutdown begins; every registered or in-progress server is eventually closed

### Requirement: Failed test-server construction cleans generated configuration
Test-server construction MUST delete its temporary configuration directory on every unsuccessful exit, including failures before container startup, while preserving cleanup failures as suppressed causes.

#### Scenario: Container factory fails after configuration generation
- **WHEN** container creation or configuration fails after a temporary directory has been created
- **THEN** the directory and its generated registration files are deleted and the original failure remains primary

#### Scenario: Container startup fails
- **WHEN** container startup or test-user creation fails
- **THEN** the container is closed, the temporary directory is deleted, and cleanup failures are suppressed on the original exception
