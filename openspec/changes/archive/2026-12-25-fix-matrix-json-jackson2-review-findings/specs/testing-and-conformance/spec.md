# Spec Delta

## ADDED Requirements

### Requirement: Codec conformance covers supported generic type shapes
The shared codec conformance suite MUST verify generic type preservation and explicit rejection of unsupported parameterized shapes.

#### Scenario: Provider runs parameterized decoding contract
- **WHEN** a codec provider runs the shared conformance suite
- **THEN** supported generic collections and records decode with their requested types and unsupported forms fail explicitly

### Requirement: Codec conformance covers wire and numeric model boundaries
The shared codec conformance suite MUST validate enum wire tokens, absent declared fields with extra-property capture, and exact integral conversion boundaries.

#### Scenario: Provider runs model mapping boundary contract
- **WHEN** a codec provider runs shared model mapping tests
- **THEN** protocol enum tokens, absent optional fields, and invalid integral values follow the shared contract
