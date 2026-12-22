# Spec Delta

## ADDED Requirements

### Requirement: JSON providers share model wire-name, extra-property, and immutable raw-tree behavior
All supported JSON providers MUST exhibit the same model wire-name mapping and `otherProperties` flattening/capture behavior. Raw event trees exposed by the SDK MUST be recursively immutable while preserving map order and JSON null values.

#### Scenario: Model contains an exceptional wire name and extra properties
- **WHEN** a model's JSON key differs from the default naming convention and contains extra properties
- **THEN** every supported codec reads and writes the same wire names and preserves the extra properties

### Requirement: Event content conversion has consistent known and unknown outcomes
JSON providers and the core event mapper MUST preserve raw event content and produce consistent typed conversion outcomes for known, unknown, invalid, redacted, and discriminator-based content.

#### Scenario: Known event content is valid
- **WHEN** registered event content matches its model
- **THEN** on-demand conversion returns the registered model

#### Scenario: Event type is unknown or known content is invalid
- **WHEN** content has an unknown event type or cannot satisfy its registered model
- **THEN** the mapper retains the type and raw content as unknown content without failing response decoding
