# Spec Delta

## ADDED Requirements

### Requirement: Shared model conformance verifies enum wire contracts
The shared model and codec conformance suite MUST verify stable protocol tokens and consistent unknown-value failures for closed enums across supported providers.

#### Scenario: All providers run closed-enum conformance
- **WHEN** supported codec providers execute the shared closed-enum contract
- **THEN** each emits and accepts the same protocol tokens and rejects unknown values consistently

### Requirement: Model compatibility tests cover public record shape
The project MUST include compatibility checks for public model record constructor and serialized component changes when model evolution is proposed.

#### Scenario: Public record component changes
- **WHEN** a public record component is added, removed, or changed
- **THEN** compatibility tests expose the source/binary and serialized-shape impact for review
