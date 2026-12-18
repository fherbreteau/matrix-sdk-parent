# Tasks

## 1. Shared Model Mapping

- [ ] 1.1 Audit model wire-name exceptions, extra-property components, explicit nulls, and tolerant-value rules against the architecture inventory; verify a complete mapping checklist is covered by tests.
- [ ] 1.2 Complete shared mapper handling for declared wire names, flattened extras, typed nested extras, discriminator cases, and prefix event types; verify core mapper unit tests cover each behavior.
- [ ] 1.3 Refactor Gson and JSON-B to adopt shared model conventions while retaining native parsing/scalar behavior; verify each provider's module tests and model corpus pass.

## 2. Event Conversion and Registry

- [ ] 2.1 Align unknown, invalid, redacted, and partially retained content outcomes and logging; verify response decoding succeeds and raw type/content remain available.
- [ ] 2.4 Enforce recursive immutability for typed SDK/add-on event content and raw/unknown event trees while preserving insertion order and nulls; verify defensive-copy, nested mutation rejection, and null-preservation tests.
- [ ] 2.2 Verify event type registry ServiceLoader contributions, duplicate rejection, and custom types; verify unique contributions resolve and duplicates fail deterministically.
- [ ] 2.3 Complete special event mappings (variable-prefix and discriminator-based content, explicit null, tolerated invalid values) only where listed by the accepted event-content design; verify fallback models and unknown outcomes with focused tests.

## 3. Shared Conformance and Documentation

- [ ] 3.1 Extend `matrix-tck` with ordered immutable raw map, null preservation, wire-name, extra-property, event conversion, unknown/invalid/redacted, and extension-provider cases; verify all four codec providers pass the same contract suite.
- [ ] 3.4 Add model/EventMapper contract tests for recursively immutable collection components in SDK and registered add-on event models; verify input collections are defensively copied and null/order are preserved.
- [ ] 3.2 Add large `/sync` fixture performance checks without eager conversion or unbounded caching; verify typed conversion remains on demand and cost is measured.
- [ ] 3.3 Update event-content and shared-mapping architecture statuses to distinguish completed behavior, known limitations, and remaining provider parity work; verify documentation agrees with tests.

## 4. Integration Verification

- [ ] 4.1 Run `./mvnw -pl matrix-core -am test` and verify core mapper/event tests pass.
- [ ] 4.2 Run codec module verification and `./mvnw -pl matrix-tck -am test`; verify Jackson 2/3, Gson, and JSON-B all meet the shared contract.
- [ ] 4.3 Review large-response behavior and Sonar duplication/coverage gates; verify no model annotations or third-party core/model dependencies were added.
