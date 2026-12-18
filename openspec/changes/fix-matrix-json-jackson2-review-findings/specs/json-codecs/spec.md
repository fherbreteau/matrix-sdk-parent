# Spec Delta

## ADDED Requirements

### Requirement: Codecs enforce strict serialization only for designated payloads
A JSON codec MUST apply Canonical JSON restrictions when the caller selects strict mode and MUST preserve the permitted numeric behavior of ordinary request mode.

#### Scenario: Fractional number in strict payload
- **WHEN** a strict payload contains a fractional number forbidden by Canonical JSON
- **THEN** serialization fails explicitly rather than emitting a non-canonical value

#### Scenario: Fractional number in ordinary request
- **WHEN** an ordinary request permits a finite fractional number
- **THEN** serialization does not reject it merely because strict mode exists

### Requirement: Parameterized decoding preserves requested type semantics
A JSON codec MUST decode supported parameterized types according to the complete requested type and MUST reject unsupported type shapes explicitly instead of falling back to a mapping path with different semantics.

#### Scenario: Supported parameterized collection or record
- **WHEN** a caller requests a supported parameterized type
- **THEN** decoding preserves the requested raw and generic types and applies the codec's normal model mapping

#### Scenario: Unsupported parameterized type shape
- **WHEN** a caller requests an unsupported parameterized type
- **THEN** decoding fails explicitly without silently using raw or alternate tree conversion semantics

### Requirement: Enum wire values are independent of presentation methods
A JSON codec MUST encode and decode closed-enum protocol values using a stable explicit wire value rather than an overridable presentation method.

#### Scenario: Enum has a protocol token distinct from its constant name
- **WHEN** a model enum constant has an explicit protocol token different from its Java name or `toString()`
- **THEN** serialization emits and deserialization accepts that protocol token

### Requirement: Extra-property capture excludes all declared model fields
A JSON codec MUST treat every declared model wire property as known even when the property is absent from the input object.

#### Scenario: Optional declared property is absent
- **WHEN** an object has an extra-properties map and omits a declared optional property
- **THEN** that property remains absent from the typed component and is not captured as an extra property

### Requirement: Numeric conversion rejects inexact or out-of-range values
A JSON codec MUST validate numeric token kind, exact integrality, and target range before converting a JSON number to an integral target type.

#### Scenario: Fractional value requested as an integer
- **WHEN** a JSON number with a fractional part is requested as an integral type
- **THEN** decoding fails explicitly rather than truncating or rounding it

#### Scenario: Value exceeds target integer range
- **WHEN** a JSON integer is outside the requested integral type's range
- **THEN** decoding fails explicitly rather than overflowing

### Requirement: Scalar-record and timestamp conversions are schema-scoped
A JSON codec MUST limit scalar-record and numeric timestamp special handling to explicitly identified SDK types or schema-defined fields.

#### Scenario: Arbitrary one-component record is requested from a scalar
- **WHEN** a caller requests a non-identifier one-component record from a JSON scalar
- **THEN** the codec does not infer identifier semantics or force access to an arbitrary record constructor

#### Scenario: Numeric timestamp target has no declared unit
- **WHEN** a numeric value is decoded for an `Instant` without a schema-defined epoch unit
- **THEN** the codec does not silently assume milliseconds

### Requirement: Typed decoding avoids unnecessary duplicate object graphs
A JSON codec MUST avoid materializing both a complete generic JSON tree and a complete typed result for ordinary typed responses when a direct typed path can preserve the same model semantics.

#### Scenario: Large typed response is decoded
- **WHEN** a large response is decoded into an ordinary typed model
- **THEN** decoding uses a path that avoids retaining two complete object graphs, while preserving raw ordered content where required
