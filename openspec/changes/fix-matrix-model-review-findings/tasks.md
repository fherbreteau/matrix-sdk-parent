# Tasks

## 1. Stable Enum Wire Contract

- [ ] 1.1 Inventory every closed enum and its Matrix v1.19 wire tokens; verify the mapping against versioned specification references and identify current codec behavior.
- [ ] 1.2 Introduce the smallest serialization-independent explicit wire-value contract and populate all closed enums; verify model module remains dependency-free and codec providers compile against it.
- [ ] 1.3 Update all codec providers to use explicit enum tokens and consistent unknown-value errors; verify round-trip and unknown-token tests for Jackson 2/3, Gson, and JSON-B.
- [ ] 1.4 Add shared enum contract tests to `matrix-tck`; verify all providers emit identical tokens and reject unknown closed-set values consistently.

## 2. Public Record Evolution Policy

- [ ] 2.1 Document public record compatibility review requirements and preferred extension/new-type strategies; verify source, binary, equality/hash, wire-shape, and extension questions are covered.
- [ ] 2.2 Add representative record compatibility checks for constructor/component and serialized-shape changes; verify intentional shape changes are surfaced for explicit review.

## 3. Integration Verification

- [ ] 3.1 Run matrix-model, codec provider, and `matrix-tck` tests; verify model and all codecs satisfy the wire contract.
- [ ] 3.2 Run `./mvnw -pl matrix-model -am test` and verify model module plus dependencies pass.
- [ ] 3.3 Review public API and serialization compatibility impact of the new enum contract and compatibility guidance; verify no JSON-library annotations or dependencies enter `matrix-model`.
