# Spec Delta

## ADDED Requirements

### Requirement: Closed enums expose stable protocol wire values
Every closed model enum MUST have a protocol wire value that is stable and independent of its Java constant name and presentation methods.

#### Scenario: Enum wire value differs from Java name
- **WHEN** a closed enum's protocol token differs from its Java constant name or presentation string
- **THEN** the model exposes the exact stable protocol token for codec use

### Requirement: Public record evolution is compatibility-reviewed
Before a public model record's components change, the SDK MUST assess source, binary, equality, and serialization compatibility and MUST document the chosen evolution strategy.

#### Scenario: Optional field is added to a public record
- **WHEN** a new optional protocol field is considered for an existing public record
- **THEN** the change documents its constructor, accessor, equality, binary, and wire-shape impact and selects a compatible extension strategy
