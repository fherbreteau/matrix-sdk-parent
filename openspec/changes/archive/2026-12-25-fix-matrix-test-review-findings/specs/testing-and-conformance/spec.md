# Spec Delta

## ADDED Requirements

### Requirement: Shared test-server registry coordinates acquisition and shutdown
The shared test-server registry MUST coordinate acquisitions with shutdown. Acquisitions already in progress when shutdown begins MUST complete registration before shutdown closes their servers; new acquisitions during shutdown MUST fail clearly. After all servers are closed and removed, the registry MUST reopen for a later JUnit session.

#### Scenario: In-progress server acquisition overlaps shutdown
- **WHEN** a server factory call began before `closeAll()` starts and completes while shutdown is in progress
- **THEN** the server is registered, closed by that shutdown, and not returned as a live server after closure

#### Scenario: New server acquisition begins during shutdown
- **WHEN** a test requests a server after registry shutdown has begun
- **THEN** acquisition fails deterministically instead of returning or registering a server

#### Scenario: New JUnit session acquires after prior shutdown
- **WHEN** `closeAll()` has completed and a later session requests a server
- **THEN** the registry is open and creates or reuses a live server for that session

### Requirement: Failed test-server construction cleans generated configuration
Test-server construction MUST delete its temporary configuration directory on every unsuccessful exit after directory creation, including failures during container creation/configuration and failures before startup. Cleanup failures MUST be suppressed on the original construction failure.

#### Scenario: Container factory or configuration fails before startup
- **WHEN** container creation or configuration fails after a temporary directory has been created
- **THEN** any created container is closed, the directory and generated registration files are deleted, and the original failure remains primary

#### Scenario: Container startup or user creation fails
- **WHEN** container startup or test-user creation fails
- **THEN** the container is closed, the temporary directory is deleted, and cleanup failures are suppressed on the original exception
