# Proposal

## Why

Applications extend the SDK by using event and state types it does not define, including those of Matrix proposals that are not yet part of the specification. The only guide, on custom event content, does not say which of these types can be sent, and tells readers to implement the sealed `RoomMessage` interface, which does not compile.

## What Changes

- Rewrite the custom event guide around what an application can do with each kind of new type: state, timeline, message type, account data and to-device. It covers registering, sending and reading, and says what is not supported.
- Add a guide on using features that are not yet in the specification: unstable identifiers, extra properties, detecting server support, and calling endpoints the SDK does not offer.
- Correct the claim that documentation examples are compile-checked.

No production code, public API or dependency changes.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `project-documentation`: the documentation must explain how to use new event and state types and unreleased specification features, with their limits, and must no longer claim that its examples are compile-checked.

## Impact

- `matrix-docs/docs/guide/` (`custom-events.md`, new `unstable-features.md`), `matrix-docs/docs/index.md`, `matrix-docs/mkdocs.yml`.
- `matrix-docs/README.md`, `AGENTS.md`: factual corrections only.
- Related change `add-custom-event-sending` removes the timeline event limitation.
