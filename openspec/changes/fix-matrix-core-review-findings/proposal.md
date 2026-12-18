# Proposal

## Why

The matrix-core review identified a rate-limit delay overflow that can cause premature retries, an unclear compatibility boundary for third-party JSON codec providers, and repository comments that violate the English-only policy. It also identified asynchronous API coverage as an accepted-design gap that should be resolved before the public API is frozen.

## What Changes

- Ensure numeric `Retry-After` values cannot overflow during parsing or conversion into milliseconds; reject invalid negative Matrix `retry_after_ms` values and cover boundaries with tests.
- Preserve complete parameterized type tokens and explicitly report unsupported generic decoding; document and test provider requirements without adding a new SPI capability API unless compatibility checks show it is necessary.
- Translate the affected `ErrorHandler` comments into English without behavior changes.
- Track and design a coherent asynchronous API strategy, including the managed `/sync` loop and shared endpoint execution approach, before adding ad hoc per-method futures.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `server-compatibility-and-sync`: Specify safe handling of rate-limit retry delays, including numeric `Retry-After` values.
- `json-codecs`: Specify explicit behavior and compatibility expectations when parameterized decoding is unsupported by a provider.

## Impact

Likely implementation areas are `matrix-core`'s `ErrorHandler`, `JsonCodec` provider contract and typed call sites, relevant core/TCK tests, and `docs/architecture/sync-async-endpoints.md`. No new dependency is anticipated. Changes to provider capability signaling must account for existing `JsonCodec` implementations and binary compatibility; no breaking API strategy is assumed in this proposal.
