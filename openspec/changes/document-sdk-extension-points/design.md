# Design

## Context

See proposal.md for motivation. Observed state:

- `EventTypeProvider` implementations are loaded with `ServiceLoader` through the thread context class loader each time a client is created.
- A custom `StateEventContent` can be sent with `sendState` and read with `getStateContent`. Account data accepts any `EventContent`. `sendToDevice` takes `EventContent` values and refuses, before sending, one whose `eventType()` differs from the requested type. Codecs write an `UnknownEventContent` as its raw content, so a type can also be sent to devices without registering it.
- No client method sends a custom timeline event: `sendMessage` takes `RoomMessage`, `sendRedaction` takes `Redaction`.
- `RoomMessage`, `Encrypted` and `VerificationStart` are sealed, so an application cannot add a `msgtype`, algorithm or verification method. `UnknownRoomMessage` carries an arbitrary `msgtype` and extra properties.
- The codecs convert camelCase component names to snake_case JSON keys.
- `VersionsResponse.unstableFeatures` exposes what the server advertises. The client has no generic request method and does not expose a password session's access token.
- `matrix-docs` has no `pom.xml` and no `src/main/java`, although several pages say its examples are compiled.

## Goals / Non-Goals

**Goals:**

- Task-oriented guidance for application and library developers using only public API.

**Non-Goals:**

- Transport, JSON codec and authentication provider guides.
- API changes; sending custom timeline events is planned in `add-custom-event-sending`.
- Making the sealed content interfaces extensible.
- Creating a Maven module to compile documentation examples.

## Decisions

- **Two pages under the existing user guide**: keep `guide/custom-events.md` (stable URL) and add `guide/unstable-features.md`. Alternative: a new navigation section, not worth it for two pages.
- **Organize by kind of type**, since support differs for each.
- **Unstable identifiers are the application's choice.** The SDK's own rule of sending stable identifiers only concerns features the SDK implements; an application may use vendor-prefixed names in its own types. The guide says they may change or disappear.
- **Direct requests use the application's own HTTP client or a `Transport` and `JsonCodec` it creates**, with a token it supplied itself through `withAccessToken`. Alternative: wrapping the authentication provider to read headers, rejected because it silently loses refresh and logout.
- **Examples verified once** against the built modules from a temporary directory.
- **Whichever change lands second updates the guide**: the timeline event section reflects the code at the time it is written.

## Risks / Trade-offs

- [Examples drift from the API] → Keep them minimal; a compiled examples module remains a follow-up.
- [Public API may change before the first release] → The pages say so.
