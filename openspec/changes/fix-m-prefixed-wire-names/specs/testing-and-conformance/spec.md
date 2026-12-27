## ADDED Requirements

### Requirement: The codec TCK covers namespaced Matrix keys
The shared codec TCK MUST verify, for every provider, the exact JSON keys of each record that has a component standing for a namespaced `m.` key.

#### Scenario: Provider runs the contract
- **WHEN** a codec runs the shared contract tests
- **THEN** a component written or read under another spelling fails them
