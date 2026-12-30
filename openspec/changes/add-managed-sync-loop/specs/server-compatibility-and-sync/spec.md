# Spec Delta

## MODIFIED Requirements

### Requirement: Single-call synchronization and managed synchronization are distinct
Implemented: The SDK MUST provide a single `/sync` call, including an asynchronous form. The SDK MUST also provide a managed loop that handles since-token progression, reconnection, and rate limiting.

#### Scenario: Application performs one synchronization request
- **WHEN** an application invokes the implemented single-call sync operation
- **THEN** it receives the result of that request

#### Scenario: Application expects automatic repeated synchronization
- **WHEN** an application starts the managed sync loop
- **THEN** the SDK chains requests until the loop is closed or fails permanently
