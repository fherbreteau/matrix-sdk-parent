# Spec Delta

## ADDED Requirements

### Requirement: Codecs convert typed map keys to and from wire names
Every codec SHALL write identifier, key identifier and protocol enum map keys as their exact Matrix string form, and SHALL restore the requested key type when decoding. A key that is not valid for its type MUST fail with the shared codec exception.

#### Scenario: Nested signatures are round-tripped
- **WHEN** device keys with signatures indexed by user ID and key identifier are serialized and decoded
- **THEN** the JSON names are the user ID and `<algorithm>:<key_identifier>`, and the decoded value equals the original

#### Scenario: Key counts indexed by algorithm
- **WHEN** a map indexed by key algorithm is serialized or decoded
- **THEN** its JSON names are the algorithm wire values

#### Scenario: Invalid key identifier
- **WHEN** a key identifier has no algorithm separator or an algorithm that is not an exact wire value
- **THEN** decoding fails with the shared codec exception

#### Scenario: Unsupported key type
- **WHEN** a map with a key that has no defined wire form is serialized
- **THEN** serialization fails with the shared codec exception

### Requirement: Codecs convert unsigned and signed one-time keys
Every codec SHALL write an unsigned key as a JSON string and a signed key as an object holding `key`, `signatures` and, when set, `fallback`, and SHALL decode both forms.

#### Scenario: Signed fallback key is uploaded
- **WHEN** a signed key marked as fallback is serialized
- **THEN** the JSON object holds `key`, `signatures` and `fallback`

#### Scenario: Claimed keys are decoded
- **WHEN** a response holds a string key and an object key
- **THEN** they decode as an unsigned and a signed key respectively

### Requirement: Unknown event content serializes as its raw content
Every codec SHALL write an unknown event content as its raw content object, wherever it appears in a payload.

#### Scenario: Custom content is nested in a to-device body
- **WHEN** an unknown content of a custom type is serialized inside the recipient maps
- **THEN** the JSON value holds only the raw content, with no `type` or `content` wrapper
