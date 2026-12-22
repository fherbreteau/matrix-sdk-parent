# Spec Delta

## ADDED Requirements

### Requirement: Codec TCK verifies cross-provider event mapping parity
The shared codec TCK MUST validate event raw-map ordering, null preservation, raw-tree immutability, model wire-name mapping, extra-property behavior, and consistent event conversion outcomes across all supported providers. Model record immutability MUST be validated by model and event-mapper contract tests.

#### Scenario: Providers run shared event-content contracts
- **WHEN** each supported codec runs the shared event-content TCK
- **THEN** all providers satisfy the same ordered raw-content and conversion behavior for shared fixtures
