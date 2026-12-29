# Proposal

## Why

The specification still marks typed event content as partially implemented, although `event-content-typing.md` reports the conversion rules as done. Nothing proves that every event type of v1.19 has a model.

## What Changes

- Add an inventory of the v1.19 event types, message types, algorithms and verification methods, checked against the registry.
- Model any entry found missing, then mark the requirement implemented.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `sdk-api-and-models`: typed content coverage is complete and checked

## Impact

- `matrix-model` and `matrix-core` tests; new records only for missing types, additive.
