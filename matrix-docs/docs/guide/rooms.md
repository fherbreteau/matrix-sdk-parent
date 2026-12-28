# Rooms

Room operations are accessed through `MatrixClient` and `RoomManagement`. Handles identify a room and provide endpoint operations; they are not a locally maintained room state or message history.

## Create and access rooms

`client.createRoom(CreateRoomRequest)` creates a room and returns its management handle. `client.getRoomById(roomId)` creates a handle without a network request. `client.getRoomByAlias(alias)` resolves an alias on the server, and `client.getJoinedRooms()` lists joined rooms.

Join using a room ID or alias with `client.joinRoom(roomIdOrAlias, via)`. Room management also exposes membership, alias/directory, message, and state-event operations corresponding to Client-Server API endpoints. Inspect the API reference for exact method signatures and request models.

## Send timeline events

`sendMessage` sends a room message and `sendRedaction` a redaction. `sendEvent` sends a content of any other timeline event type, including a [custom one](custom-events.md#timeline-events). All three take a transaction ID, which makes a retry idempotent.

## Room-version-dependent operations

Knocking, the `knock`, `restricted` and `knock_restricted` join rules and additional creators depend on the room version. The SDK checks `knockRoom` with a room ID, `sendState` with a `JoinRules` content, and `additional_creators` in `createRoom` and `upgrade`. When the version of the room is known not to support the operation, it throws `RoomUpgradeRequiredMatrixException` without sending it; the exception gives the room, its version and the refused feature. An unreadable or unknown room version does not prevent sending. See [compatibility](../compatibility.md#room-versions).

## Limitations

The SDK does not keep a local room state or message timeline. Applications that need a durable room view must build that separately and account for both sync and application-service modes. Power-level content from rooms older than room version 10 is not typed when its values use unsupported non-integer representations; see [compatibility](../compatibility.md).
