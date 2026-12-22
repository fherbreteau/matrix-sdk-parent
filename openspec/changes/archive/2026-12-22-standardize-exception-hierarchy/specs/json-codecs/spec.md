# Spec Delta

## ADDED Requirements

### Requirement: JSON codec failures use the shared codec exception contract
A JSON codec MUST report blocking serialization and parsing failures as `CodecMatrixException`, using an appropriate SDK or Matrix error code and preserving the cause without including sensitive payload contents in the message.

#### Scenario: Serialization cannot represent a value
- **WHEN** a value cannot be serialized under the selected mode
- **THEN** the codec throws `CodecMatrixException` with the applicable code and original cause

#### Scenario: Response JSON cannot be parsed or mapped
- **WHEN** JSON is malformed or cannot be mapped to the requested model
- **THEN** the codec throws `CodecMatrixException` with an SDK bad-response code and original cause
