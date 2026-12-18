# Spec Delta

## ADDED Requirements

### Requirement: Recognized model records expose recursively immutable collection values
The SDK MUST defensively copy and recursively expose collection-valued components of recognized model records as immutable lists, sets, and maps. Copies MUST preserve map iteration order and JSON null elements/values. This applies to SDK records and registered add-on event-content records.

#### Scenario: Model receives mutable nested collection input
- **WHEN** a recognized model record is constructed with mutable nested collections
- **THEN** its exposed collection graph is immutable and later input mutation does not change the record

#### Scenario: Model collection contains null values
- **WHEN** a recognized model collection contains null elements or values
- **THEN** its immutable copy preserves those nulls and map iteration order

### Requirement: Raw JSON trees and unknown event content are recursively immutable
The SDK MUST expose raw JSON trees and `UnknownEventContent` through recursively immutable maps/lists while preserving insertion order and null values.

#### Scenario: Caller receives unknown event content
- **WHEN** event content cannot be converted to a registered model
- **THEN** the raw unknown content remains ordered, preserves nulls, and rejects mutation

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
