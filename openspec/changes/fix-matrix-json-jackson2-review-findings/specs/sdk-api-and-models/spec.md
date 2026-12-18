# Spec Delta

## ADDED Requirements

### Requirement: Public record evolution is compatibility-reviewed
Before a public model record's components change, the SDK MUST assess source, binary, equality, and serialization compatibility and MUST document the chosen evolution strategy.

#### Scenario: Optional wire field is added to a public record
- **WHEN** a new optional protocol field is considered for an existing public record
- **THEN** the change documents its constructor, accessor, equality, binary, and wire-shape impact and selects a compatible extension strategy
