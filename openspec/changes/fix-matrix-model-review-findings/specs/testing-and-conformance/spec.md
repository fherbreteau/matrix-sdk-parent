# Spec Delta

## ADDED Requirements

### Requirement: Shared model conformance verifies collection immutability
The project MUST test recursive defensive immutability at SDK conversion boundaries for recognized model records, registered add-on event content, raw JSON trees, and unknown event content, including map order and null preservation. Add-on constructor immutability remains a recommendation rather than an SDK conformance requirement.

#### Scenario: Model and raw-content immutability contracts run
- **WHEN** model, event-mapper, and codec conformance tests run
- **THEN** mutations are rejected at every exposed collection depth and input mutations do not alter recognized model values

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
