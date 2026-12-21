# Tasks

## 1. Recursive Model Immutability

- [x] 1.1 Implement a dependency-free recursive defensive-copy utility for recognized model collection values and raw/unknown JSON trees; verify nested maps/lists/sets preserve insertion order and nulls while rejecting mutation.
- [x] 1.2 Apply immutable copies at model construction/conversion boundaries for SDK records and registered add-on `EventContent`; document that add-on authors SHOULD follow the same convention where practical without imposing it on direct construction; verify later mutation of source collections cannot alter returned model values.
- [x] 1.3 Add model and EventMapper tests for typed records, add-on event models, raw maps, and `UnknownEventContent`; verify all exposed collection depths are immutable and null/order semantics hold.

## 2. Stable Enum Wire Contract

- [x] 2.1 Inventory every closed enum and its Matrix v1.19 wire tokens; verify the mapping against versioned specification references and identify current codec behavior.
- [x] 2.2 Introduce the smallest serialization-independent explicit wire-value contract and populate all closed enums; verify model module remains dependency-free and codec providers compile against it.
- [x] 2.3 Update all codec providers to use explicit enum tokens and consistent unknown-value errors; verify round-trip and unknown-token tests for Jackson 2/3, Gson, and JSON-B.
- [ ] 2.4 Add shared enum contract tests to `matrix-tck`; verify all providers emit identical tokens and reject unknown closed-set values consistently.

## 3. Public Record Evolution Policy

- [ ] 3.1 Document public record compatibility review requirements and preferred extension/new-type strategies; verify source, binary, equality/hash, wire-shape, and extension questions are covered.
- [ ] 3.2 Add representative record compatibility checks for constructor/component and serialized-shape changes; verify intentional shape changes are surfaced for explicit review.

## 4. Integration Verification

- [ ] 4.1 Run matrix-model, codec provider, and `matrix-tck` tests; verify model immutability, enum wire contracts, and provider parity.
- [ ] 4.2 Run `./mvnw -pl matrix-model -am test` and verify model module plus dependencies pass.
- [ ] 4.3 Review public API and serialization compatibility impact of the new enum and immutability contracts; verify no JSON-library annotations or dependencies enter `matrix-model`.
