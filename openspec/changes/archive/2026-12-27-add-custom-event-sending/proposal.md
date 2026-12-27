# Proposal

## Why

An application can register a custom event type and read it, but `RoomManagement` has no way to send it as a timeline event: only messages, redactions and state events can be sent. This blocks custom event types and features of Matrix proposals that add timeline events.

## What Changes

- Add `EventId sendEvent(String transactionId, EventContent content)` to `RoomManagement`, sending the content with the type returned by `eventType()`.
- Refuse state event contents, which belong to `sendState`.
- Allow `UnknownEventContent`, so an application can send a raw content without registering a type.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `sdk-api-and-models`: the client sends timeline events of any type.

## Impact

`RoomManagement` and its implementation in `matrix-core`, their tests, `CHANGELOG.md` and the room and custom event guides. No model, SPI or dependency change.
