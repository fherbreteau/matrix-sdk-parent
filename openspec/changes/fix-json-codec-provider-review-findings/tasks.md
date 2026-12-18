# Tasks

## 1. Shared Model Conversion

- [ ] 1.1 Align Gson's observable behavior with the shared identifier, wire-name, extra-property, and record-mapping contract; reuse `ModelJsonMapper` where practical; verify round-trip fixtures for `UserId`, exceptional names, and declared fields with extras.
- [ ] 1.2 Align JSON-B's observable behavior with the same shared model contract; reuse `ModelJsonMapper` where practical; verify output and decoding match Jackson providers on shared fixtures.
- [ ] 1.3 Add exact explicit enum wire-value handling across Gson/JSON-B without presentation-based or case-insensitive fallback; verify all closed enum TCK cases use exact tokens.

## 2. Type and Value Validation

- [ ] 2.1 Extend JSON-B generic conversion to the supported collection/map/record shapes required by `TypeRef`; verify nested collections and parameterized records decode with correct element/value classes.
- [ ] 2.2 Reject invalid Boolean JSON kinds in JSON-B and preserve boxed-versus-primitive null semantics; verify true, false, boxed null, primitive null, string, and numeric inputs.
- [ ] 2.3 Preserve JSON nulls and map order in Gson/JSON-B parse trees; verify raw JSON trees and `UnknownEventContent` are recursively immutable, while recognized model collection immutability is enforced at the model/conversion boundary.
- [ ] 2.4 Add an explicit documented no-argument constructor to Gson provider; verify `ServiceLoader` construction and zero Javadoc warnings through Maven Javadoc validation.

## 3. Shared Conformance and Documentation

- [ ] 3.1 Extend shared codec TCK for identifier scalar serialization, exceptional wire names/extras, generic records, boxed/primitive Boolean null cases, exact enum tokens, null collection values, and immutable ordered raw JSON trees; verify all four codec providers pass.
- [ ] 3.2 Update codec/provider architecture documentation to record behavioral parity and model-owned immutable collection decisions; verify status reflects implemented behavior only.

## 4. Model Collection Contract

- [ ] 4.1 Implement recursive immutable collection copying at recognized model construction/conversion boundaries, including SDK and add-on `EventContent`; verify nested lists/maps/sets, input defensive-copy behavior, insertion order, and null preservation.
- [ ] 4.2 Update model/event mapper tests and documentation for immutable typed models and immutable raw/unknown content; verify mutable JSON parser temporaries do not escape to callers.

## 5. Integration Verification

- [ ] 5.1 Run `./mvnw -pl matrix-json-gson,matrix-json-jsonb -am test` and verify focused provider suites pass.
- [ ] 5.2 Run `./mvnw -pl matrix-tck -am test` and verify all provider contracts pass.
- [ ] 5.3 Run clean Maven module Javadoc validation and verify no warnings remain; this check is performed by module/CI validation, not the codec TCK.
