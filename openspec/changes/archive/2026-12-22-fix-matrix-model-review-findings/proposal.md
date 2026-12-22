# Proposal

## Why

The model review found that enum wire values lack a uniform representation independent of Java naming and presentation, while public record evolution can break constructors, accessors, equality, and serialized shape. Unknown closed-enum values also need a documented, consistent failure contract across providers.

## What Changes

- Establish a stable protocol wire-value contract for closed enums that codecs and the TCK can consume without relying on `toString()` conventions.
- Require recognized model records, including registered add-on event-content records, to recursively copy collection components into immutable values while preserving order and JSON nulls; expose raw/unknown JSON trees immutably as well.
- Document and test consistent handling of unknown values in closed enums, keeping enums limited to specification-defined values.
- Define public record evolution policy before API freeze, including when to use extension maps or new response types and how constructor/component changes are compatibility-reviewed.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `sdk-api-and-models`: Specify closed enum wire-value and public record evolution contracts.
- `json-codecs`: Specify codecs' obligation to serialize/deserialize closed enums using the stable model wire value and to fail consistently for unknown values.
- `testing-and-conformance`: Require shared tests for enum wire values and compatibility-sensitive model serialization shapes.

## Impact

Expected areas include `matrix-model` enum definitions, JSON codec providers, `matrix-tck`, model serialization compatibility tests, and API evolution documentation. Public model types and codec behavior are affected; avoid a migration that silently changes existing wire representations, and assess source, binary, and serialization compatibility before selecting the contract.
