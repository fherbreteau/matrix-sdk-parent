# Shared JSON model mapping across codec providers

Status: **partially implemented; Jackson 2 and Jackson 3 use `ModelJsonMapper`, Gson and JSON-B adoption and Sonar duplication reduction remain open**
Scope: `matrix-core` model-to-neutral-JSON mapping and Jackson provider deduplication; follow-up adoption by Gson and JSON-B

## Context

Jackson 2 and Jackson 3 use different library APIs (`com.fasterxml.jackson.*` and `tools.jackson.*`), but both providers must apply the same Matrix model conventions: Java-record component names map to Matrix wire names, `otherProperties` is flattened when serializing and captures unknown keys when deserializing, SDK identifier records serialize as scalar strings, and JSON tree values preserve insertion order and compatible scalar values.

Initially, these rules were implemented separately in both Jackson providers. The duplication created maintenance risk: a wire-name exception or record behavior could be fixed in one provider and missed in the other. It also caused SonarCloud to report a high duplicated-lines density on PR #29, despite the providers needing distinct Jackson 2 and Jackson 3 tree handling.

## Decision proposed

Keep Jackson-specific parsing and tree APIs inside each provider. Move only provider-independent conversion of SDK model values to and from a neutral JSON-compatible Java tree into `matrix-core` as `ModelJsonMapper`.

The neutral tree consists of `null`, `String`, `Boolean`, `Number`, insertion-ordered `Map<String, Object>`, and `List<Object>`. `ModelJsonMapper` has no Jackson, Gson, JSON-B, reflection-library, or other third-party dependencies. Each codec remains responsible for:

- parsing its native JSON tree;
- converting native tree nodes to neutral tree values while preserving insertion order and numeric semantics;
- converting primitive and provider-specific target values using its native library;
- translating any mapping or parsing failures into `CodecMatrixException`.

The shared mapper is responsible for:

- converting SDK identifiers, enums, temporal values, arrays, collections, maps, and records to neutral tree values;
- applying the common camelCase-to-wire-name convention and the explicit Matrix wire-name exceptions;
- flattening `otherProperties` and `other` record components into the containing JSON object;
- converting neutral maps into SDK records through a provider-supplied fallback for scalar and provider-specific values;
- recursively converting neutral JSON values into parameterized collections, maps, arrays, and nested records, leaving provider-specific scalar conversion to the fallback;
- parsing duration strings as either millisecond counts or ISO-8601 durations consistently across providers;
- applying shared exact-integer validation for bounded integer targets;
- assigning unknown keys to `otherProperties`/`other` where the record exposes such a component.

This is a common SDK mapping utility, not a codec SPI and not an extension point for arbitrary Jackson-specific configuration. Keep it in `matrix-core` only while it can remain dependency-free and consistent with the core/model dependency rules.

## Behavior and compatibility requirements

- Preserve existing JSON wire names, model property handling, null behavior, and extra-property collision policy.
- Preserve insertion order while materializing neutral maps and lists. The canonical writer may later sort keys for serialization; that is a separate serialization concern.
- Preserve JSON number values without lossy coercion before the provider-specific conversion or canonical writer handles them.
- Preserve support for model classes and custom records accepted by both providers; do not restrict conversion to a hard-coded set of SDK record classes.
- Keep `JsonCodec`, `matrix-model`, and provider dependencies unchanged by this mapping refactor. `ModelJsonMapper` is a public core utility for cross-module use and therefore needs complete Javadoc and focused tests.
- Do not silently change behavior for malformed values. Provider wrappers remain responsible for surfacing conversion failures with the established `CodecMatrixException` behavior.

### API compatibility

`ModelJsonMapper` is additive to `matrix-core`; existing `JsonCodec` providers and callers need not adopt it immediately. There is no change to model serialization shape or the codec SPI. Because the helper is public for use by implementation modules, treat future signature changes as API changes and keep the neutral tree/JDK-only contract narrow. No `matrix-model` annotations or third-party dependencies are introduced.

## Adoption order

1. Add `ModelJsonMapper` to `matrix-core` with focused tests for wire names, identifier/scalar handling, records, arrays/collections/maps, unknown properties and flattened extras. **Implemented in PR #29.**
2. Refactor Jackson 2 and Jackson 3 to use the shared model-to-neutral-tree conversion and wire-name mapping; leave native parsing, tree traversal, scalar conversion, and provider error wrapping local. **Implemented in PR #29.**
3. Run Jackson 2 and Jackson 3 module verification, the shared codec TCK, and the core tests. Compare representative inputs/outputs against the pre-refactor provider behavior. **Local verification passed:** `./mvnw -pl matrix-json-jackson3 -am verify`, `./mvnw -pl matrix-tck -am test`, and `./mvnw -pl matrix-json-jackson2 -am verify`.
4. Keep the shared recursive conversion limited to neutral values and JDK types. Providers must still own native tree traversal, parsing, numeric node interpretation, and serialization. Add tests for type validation and nested generic conversion in `matrix-core`, and provider integration tests for native-node-to-neutral-tree adapters.
5. Re-run the PR Sonar analysis. The target is to remove Jackson2/Jackson3 clone blocks without excluding files or suppressing duplication rules; other quality-gate conditions must continue to pass. **Still open:** PR #29 previously measured new-code coverage at 83.4%, while duplicate-line density remained 10.2% (threshold below 3%). The shared conversion refactor has not yet been validated against the updated quality gate.
5. After #29 lands, consider separate follow-up PRs for Gson and JSON-B to adopt the utility. Their providers should not change merely because the helper exists; adoption must be covered by each provider's own tests and TCK and must preserve each library's current behavior.

## Why Gson and JSON-B adoption is follow-up work

PR #29 only changes `matrix-core`, Jackson 2, and Jackson 3. The shared helper is intended to be available to the other providers, but **Gson and JSON-B are not using it yet**. Their current parsing trees, union handling, and value coercion have provider-specific behavior that needs independent compatibility work.

When those providers are updated, each should delegate only the shared model conventions and retain its native parsing/conversion adapter. Do not make #30 or #31 depend on this helper before #29 has merged into their base branch; after merge, create follow-up changes that run the provider's module verification, shared TCK, and coverage gate. No behavior change should be inferred merely from the helper being present in `matrix-core`.

## Out of scope

- Moving Jackson `JsonNode` parsing or native numeric coercion into `matrix-core`.
- Introducing Jackson 2 as a dependency of Jackson 3, or vice versa.
- Adding Jackson/Gson/JSON-B APIs or annotations to `matrix-model`.
- Replacing `CanonicalJsonWriter` or the `JsonSerializationMode` contract.
- Claiming Gson/JSON-B adoption until their implementation and tests actually use `ModelJsonMapper`.

## Validation

For the Jackson change series, run:

```bash
./mvnw -pl matrix-json-jackson3 -am verify
./mvnw -pl matrix-tck -am test
./mvnw -pl matrix-json-jackson2 -am verify
```

The implementation is complete for the Jackson providers only when these checks pass and the PR quality gate confirms the duplication density is below its configured threshold. Gson and JSON-B adoption is follow-up work, not part of the Jackson completion claim.
