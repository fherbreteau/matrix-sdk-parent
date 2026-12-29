# Proposal

## Why

Provider validation is marked partially implemented. The buffered transport contract only checks body presence and charsets: nothing shared verifies what is sent, error statuses, communication failures, asynchronous calls or concurrent use, although the requirements demand them.

## What Changes

- Extend the shared transport contracts to cover those behaviours for every provider.
- Map each transport and codec requirement to the contract tests that prove it.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `testing-and-conformance`: every transport and codec requirement is traced to a shared test

## Impact

- `matrix-tck`; transport fixes if a new test fails.
- Implement after `fix-apache5-async-cancellation`: without it, the new cancellation case can fail intermittently on Apache.
- Integration coverage against a homeserver is left to the change `client-server-integration-tests`.
