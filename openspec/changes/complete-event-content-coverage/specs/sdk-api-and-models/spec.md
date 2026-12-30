# Spec Delta

## MODIFIED Requirements

### Requirement: Event records preserve raw content for on-demand typed conversion
Implemented: Event model records SHALL retain event `content` as raw ordered JSON-compatible maps and expose conversion through `EventMapper`. `matrix-core` performs typed conversion on demand. Invalid or unknown content MUST be returned as unknown content, and every event type of the reference specification version MUST have a registered model or a documented reason for having none.

#### Scenario: Application reads content from an event
- **WHEN** an application requests typed content using the configured event mapper
- **THEN** known content is converted to its registered model and unknown or unconvertible content is represented as `UnknownEventContent`

#### Scenario: A specification event type has no model
- **WHEN** the inventory holds a type with neither a registered model nor a reason
- **THEN** the build fails
