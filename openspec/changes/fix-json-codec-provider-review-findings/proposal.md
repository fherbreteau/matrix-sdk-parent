# Proposal

## Why

The provider review found JSON-B and Gson behavior that differs from the shared codec/model contract, including identifier and wire-name handling, unsupported generic targets, invalid Boolean coercion, and enum case tolerance. The model layer must own defensive immutable collection semantics so parser implementations cannot expose mutable collections or lose JSON null values. Gson and JSON-B also duplicate shared model mapping rules, increasing the risk of cross-provider drift.

## What Changes

- Align all providers' observable model-conversion behavior for identifiers, exceptional wire names, extras, and record conversion; `ModelJsonMapper` may be reused but is not mandated as an implementation detail.
- Support the generic collection, map, and record shapes required by the shared `TypeRef` contract, rejecting invalid or unsupported data explicitly.
- Align Boolean and enum decoding semantics with the shared TCK and Matrix wire contract.
- Preserve JSON nulls while parsing, then rely on recognized model records to create recursively immutable, defensively copied collections. Raw JSON trees and unknown event content remain outside typed model construction but are also exposed immutably.
- Move the SPI overloads and neutral-tree-to-Java binding of all four providers into a shared `AbstractNeutralJsonCodec` base class.
- Change scalar decoding where providers differed: reject a standalone empty `RoomAlias`, accept integral decimals such as `1.0` as integer call versions and push values, reject non-numbers for decimal targets, and decode byte input as UTF-8.
- Add the missing explicit Gson constructor Javadoc and verify warning-free module Javadocs through Maven/CI, not the codec TCK.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `json-codecs`: Require consistent identifier/model mapping, supported parameterized decoding, strict type validation, and enum wire behavior across providers.
- `testing-and-conformance`: Extend shared codec contracts to cover the specific provider gaps; Javadoc warnings are checked by Maven/CI, not the TCK.

## Impact

Affected areas are `matrix-json-jackson2`, `matrix-json-jackson3`, `matrix-json-gson`, `matrix-json-jsonb`, `matrix-core` (shared model mapping and the new public `AbstractNeutralJsonCodec` class), `matrix-model`, `matrix-tck`, provider tests, and architecture documentation. Preserve native JSON tree handling and avoid adding serialization annotations or third-party dependencies to core/model modules.
