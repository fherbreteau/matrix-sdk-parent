## MODIFIED Requirements

### Requirement: Recognized model records expose recursively immutable collection values
The SDK MUST defensively copy and recursively expose collection-valued components of SDK model records as immutable lists, sets, and maps at SDK decoding and conversion boundaries. Copies MUST preserve map iteration order and JSON null elements/values.

#### Scenario: SDK decodes a model with mutable nested collection input
- **WHEN** the SDK decodes a recognized SDK or registered add-on model record with mutable nested collections
- **THEN** the returned model exposes an immutable collection graph and later input mutation does not change the returned value

#### Scenario: Model collection contains null values
- **WHEN** a recognized model collection contains null elements or values
- **THEN** its immutable copy preserves those nulls and map iteration order

#### Scenario: Add-on author constructs a record directly
- **WHEN** an add-on event-content record is constructed by its author instead of through an SDK conversion
- **THEN** the SDK does not require its constructor to enforce immutability, although the same defensive copy is recommended
