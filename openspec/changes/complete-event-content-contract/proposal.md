# Proposal

## Why

The accepted event-content architecture is only partially complete: some model wire-name and extra-property mappings are inconsistent across codecs, certain variable/discriminator content cases remain unmapped, and invalid/unknown conversions do not yet follow one fully tested cross-provider contract. These gaps can make events lose typed content or behave differently depending on the installed codec.

## What Changes

- Complete shared model wire-name and extra-property conversion behavior across all codecs, preserving raw ordered event content and typed on-demand conversion.
- Align unknown, invalid, redacted, and discriminator-based event conversion behavior and logging across supported providers.
- Cover event-type provider registration, duplicate rejection, special variable-prefix content mappings, explicit-null behavior, and documented tolerant-value cases where still missing.
- Make recognized SDK and add-on event-content models expose recursively immutable, defensively copied collections; make raw event trees and `UnknownEventContent` recursively immutable while preserving map order and JSON null values.
- Extend the shared codec TCK and event model tests to verify consistent behavior and preserve `/sync` decoding performance characteristics.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `json-codecs`: Complete cross-provider model mapping and event-content conversion contract.
- `sdk-api-and-models`: Specify event raw-content preservation and typed conversion outcomes.
- `testing-and-conformance`: Add shared tests for event conversion, unknown/invalid content, and model mapping parity.

## Impact

Expected areas include `matrix-core` `ModelJsonMapper`/event mapper and registry, all four codec providers, `matrix-model` event content types, `matrix-tck`, and event-content architecture documentation. Preserve serialization-library independence of model types and avoid new dependencies in `matrix-core` or `matrix-model`.
