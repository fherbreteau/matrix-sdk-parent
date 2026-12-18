# Spec Delta

## ADDED Requirements

### Requirement: Shared codec conformance covers provider-specific mapping edge cases
The shared codec TCK MUST cover identifier scalar serialization, exceptional wire names with extra properties, supported nested parameterized records, nullable/primitive Boolean validation, exact enum token matching, preservation of JSON null collection values, and immutable raw JSON tree exposure. Model immutability itself is validated by model contract tests, not by codec-specific collection wrappers.

#### Scenario: Each codec provider runs the extended contract
- **WHEN** a supported JSON provider runs the shared codec TCK
- **THEN** it satisfies the same model-mapping and invalid-value behavior for the shared fixtures

