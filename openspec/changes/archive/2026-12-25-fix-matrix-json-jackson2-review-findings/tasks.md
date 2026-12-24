# Tasks

## 1. Shared Codec and Model Contracts

- [x] 1.1 Finalize compatibility-safe explicit enum wire-value contract and audit all model enums against Matrix v1.19; verify each value against specification references and record compatibility implications.
- [x] 1.2 Implement parameterized type resolution for supported collections, maps, arrays, and parameterized records; verify supported shapes preserve complete `TypeRef` semantics and unsupported shapes fail explicitly.
- [x] 1.3 Implement declared-property tracking for extra-properties models and validate numeric token, integrality, and target range; verify absent aliases, fractional inputs, and boundary/overflow cases in focused tests.
- [x] 1.4 Restrict scalar-record and timestamp conversions to identified model types/schema fields; verify arbitrary one-field records and timestamps without units do not receive inferred conversions.
- [x] 1.5 Extend shared codec TCK and documentation for enum tokens, generic decoding, extra properties, numeric boundaries, and unsupported forms; verify Gson, Jackson 2/3, and JSON-B contract tests pass.

## 2. Jackson 2 Serialization and Decoding

- [x] 2.1 Use the shared strict serialization mode for Canonical JSON payloads and preserve request-mode fractional values; verify strict fractional and negative-zero cases fail while allowed request fractions serialize.
- [x] 2.2 Replace enum presentation-string behavior with the shared stable wire-value contract; verify all enum round trips, including tokens differing from names and `toString()`.
- [x] 2.3 Apply type and model mapping corrections consistently in Jackson 2, with explicit failures instead of raw/tree fallbacks; verify focused Jackson 2 tests and TCK cases pass.
- [x] 2.4 Evaluate direct typed decoding for ordinary responses while retaining raw ordered event-content handling; verify large `/sync` fixtures have mapping parity and benchmark demonstrates reduced peak allocation before adopting the optimized path.

## 3. Public Model Compatibility Policy

- [x] 3.1 Document record-component evolution policy and compatibility review checklist; verify it explicitly addresses source, binary, equality/hash, serialization, and extension alternatives.
- [x] 3.2 Add model compatibility tests for representative record constructor/component and wire-shape changes; verify the tests fail when a serialized component contract changes unexpectedly.

## 4. Integration Verification

- [x] 4.1 Run focused Jackson 2 tests and all codec TCK provider tests; verify every supported provider follows shared wire and conversion contracts.
- [x] 4.2 Run `./mvnw -pl matrix-json-jackson2 -am test` and verify provider plus dependencies pass.
- [x] 4.3 Review all Matrix-derived wire values and numeric restrictions against the versioned v1.19 specification references; verify changes do not introduce codec-library annotations or dependencies into `matrix-model`.

## 5. Verification Findings

- [x] 5.1 Reject fractional and out-of-range push values in record fields; bound integral conversion before expanding digits.
- [x] 5.2 Read numbers as epoch milliseconds only for `Instant` record components, not for standalone targets.
- [x] 5.3 Build generic arrays with their requested component type and reject unsupported collection and map classes.
- [x] 5.4 Measure the memory cost of decoding a large response and record the direct typed decoding decision.
- [x] 5.5 Run `./mvnw clean verify` and validate the change.

## 6. Open Points

- [x] 6.1 Serialize `Instant` record components as epoch milliseconds; keep standalone values as ISO-8601 strings.
- [x] 6.2 Reject enums without a declared wire value when serializing and decoding.
- [x] 6.3 Run `./mvnw clean verify` and validate the change.
