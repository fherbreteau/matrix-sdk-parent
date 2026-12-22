# Spec Delta

## ADDED Requirements

### Requirement: Event models preserve raw ordered content for lazy conversion
Event models MUST retain raw event content as ordered JSON-compatible maps and provide typed content conversion on demand without making response decoding fail for unknown or invalid content.

#### Scenario: Application requests typed content for a registered valid event
- **WHEN** an application requests content conversion for a registered event type with valid content
- **THEN** the event mapper returns the registered model type

#### Scenario: Application requests typed content for unknown or invalid event content
- **WHEN** the event type is unknown or content cannot be mapped to the registered type
- **THEN** the mapper returns an unknown-content value containing the original type and raw content

### Requirement: Event content and raw event trees are recursively immutable
Typed SDK and registered add-on `EventContent` values MUST expose collection components as recursively immutable defensive copies. Raw event trees and `UnknownEventContent` MUST also expose recursively immutable maps/lists while preserving map insertion order and JSON nulls.

#### Scenario: Typed event content includes nested collections
- **WHEN** a registered event is converted from raw content containing nested lists or maps
- **THEN** its typed collection graph is immutable, preserves order and nulls, and is independent from later mutation of source data

#### Scenario: Unknown event content contains nested collections
- **WHEN** content cannot be mapped and is returned as `UnknownEventContent`
- **THEN** the raw map and nested collections are immutable while preserving insertion order and null values

### Requirement: Event type extensions reject duplicate registrations
The SDK MUST allow event type contributions through the documented extension mechanism and MUST reject duplicate event type registrations deterministically.

#### Scenario: Add-on contributes a unique event type
- **WHEN** an add-on registers an event type not already registered
- **THEN** the mapper makes the type available for on-demand conversion

#### Scenario: Add-on contributes a duplicate event type
- **WHEN** a contribution duplicates a built-in or previously registered event type
- **THEN** client construction fails deterministically with the documented SDK error
