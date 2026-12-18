# Spec Delta

## ADDED Requirements

### Requirement: Codecs use stable model enum wire values
Every JSON codec MUST serialize and deserialize closed model enums using their explicit stable protocol wire values, independent of Java naming and presentation conventions.

#### Scenario: Provider processes an enum with a custom protocol token
- **WHEN** a codec serializes or deserializes a model enum whose protocol token differs from its constant name
- **THEN** it emits or accepts the protocol token consistently

### Requirement: Unknown closed-enum values fail consistently
JSON codecs MUST fail explicitly and consistently when decoding an unknown value of a closed specification enum; they MUST NOT silently map it to an unrelated enum value.

#### Scenario: Server returns a value not in the SDK enum
- **WHEN** a codec decodes a token not defined by the closed enum
- **THEN** decoding fails through the documented codec error contract
