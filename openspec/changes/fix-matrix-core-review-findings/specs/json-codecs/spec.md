# Spec Delta

## ADDED Requirements

### Requirement: Parameterized decoding preserves type information and reports unsupported providers
Core operations that require parameterized JSON decoding MUST retain and use the complete type token. Providers that do not support the requested parameterized type MUST fail explicitly rather than silently decoding as a raw type; provider requirements for core operations using parameterized decoding MUST be documented and tested.

#### Scenario: Provider supports parameterized decoding
- **WHEN** a core operation requests a value with generic arguments from a provider that supports parameterized decoding
- **THEN** decoding uses the complete requested type

#### Scenario: Provider does not support parameterized decoding
- **WHEN** a core operation requiring generic decoding is used with a provider that lacks that support
- **THEN** the incompatibility is explicitly reported without erasing generic type information

#### Scenario: Existing provider implements only class-based decoding
- **WHEN** an existing provider is used for a class-based operation
- **THEN** the provider remains usable without requiring parameterized decoding support

#### Scenario: Core operation requires parameterized decoding
- **WHEN** a core operation requires a parameterized response type
- **THEN** provider documentation and conformance tests identify that requirement and the operation fails explicitly with an unsupported provider
