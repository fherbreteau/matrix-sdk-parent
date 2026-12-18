# Spec Delta

## ADDED Requirements

### Requirement: Recognized model records expose recursively immutable collection values
The SDK MUST defensively copy and recursively expose collection-valued components of recognized model records as immutable lists, sets, and maps. Copies MUST preserve map iteration order and JSON null elements/values. This requirement applies to SDK and registered add-on model records, including typed event content.

#### Scenario: Model record receives a mutable nested collection
- **WHEN** a recognized model record is constructed with a mutable collection containing nested collections
- **THEN** its exposed collection graph is immutable and later mutation of the input collections does not change the record's values

#### Scenario: Model collection contains JSON null values
- **WHEN** a recognized model record contains a list element or map value that is null
- **THEN** the immutable copied collection preserves that null value

#### Scenario: Registered add-on event content contains collections
- **WHEN** an `EventContent` contributed by an add-on is converted from raw event data
- **THEN** its recognized model collections follow the same recursive immutability and null-preservation contract

### Requirement: Raw JSON trees and unknown event content are recursively immutable
The SDK MUST preserve raw JSON tree structure, map insertion order, and null values while exposing raw and unknown event data through recursively immutable maps and lists.

#### Scenario: Application reads unknown event content
- **WHEN** an event is returned as `UnknownEventContent`
- **THEN** its raw content and nested maps/lists preserve order and nulls but reject mutation
