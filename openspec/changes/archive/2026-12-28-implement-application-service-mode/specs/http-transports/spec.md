# Spec Delta

## ADDED Requirements

### Requirement: Shared HTTP transports support concurrent client use
HTTP transport providers used by a shared application-service context MUST support concurrent requests safely, or document and enforce a serialized-use contract that does not corrupt requests.

#### Scenario: Several virtual-user clients issue requests concurrently
- **WHEN** requests from multiple virtual-user clients use the shared transport at the same time
- **THEN** each request and response remains independent and correctly associated
