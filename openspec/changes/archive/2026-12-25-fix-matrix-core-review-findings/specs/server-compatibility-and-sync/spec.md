# Spec Delta

## ADDED Requirements

### Requirement: Rate-limit retry delays are parsed without overflow
The SDK MUST parse numeric HTTP `Retry-After` values and convert seconds to milliseconds without arithmetic overflow. It MUST reject negative Matrix `retry_after_ms` values rather than exposing them as retry delays.

#### Scenario: Numeric Retry-After exceeds the parser's numeric range
- **WHEN** a server returns a digit-only delta-seconds value too large for signed 64-bit parsing
- **THEN** the SDK exposes a non-negative saturated delay rather than failing or producing a shorter delay

#### Scenario: Numeric Retry-After exceeds millisecond multiplication range
- **WHEN** a server returns a parsed delta-seconds value whose multiplication by 1000 would overflow
- **THEN** the SDK exposes a non-negative saturated delay rather than a negative or shortened delay

#### Scenario: Retry delay is within representable range
- **WHEN** a server returns a numeric delta-seconds value whose millisecond conversion is representable
- **THEN** the SDK exposes the exact converted delay

#### Scenario: Matrix retry_after_ms is negative
- **WHEN** a server returns a negative Matrix `retry_after_ms` value
- **THEN** the SDK rejects the invalid delay with a `CodecMatrixException` (`SDK_BAD_RESPONSE`) instead of exposing a negative retry interval

#### Scenario: HTTP-date Retry-After is in the past
- **WHEN** a server returns a valid HTTP date earlier than the current time
- **THEN** the SDK exposes zero delay
