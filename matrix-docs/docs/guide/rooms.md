# Rooms

Room operations are accessed through `MatrixClient` and `RoomManagement`. Handles identify a room and provide endpoint operations; they are not a locally maintained room state or message history.

## Create and access rooms

`client.createRoom(CreateRoomRequest)` creates a room and returns its management handle. `client.getRoomById(roomId)` creates a handle without a network request. `client.getRoomByAlias(alias)` resolves an alias on the server, and `client.getJoinedRooms()` lists joined rooms.

Join using a room ID or alias with `client.joinRoom(roomIdOrAlias, via)`. Room management also exposes membership, alias/directory, message, and state-event operations corresponding to Client-Server API endpoints. Inspect the API reference for exact method signatures and request models.

## Send timeline events

`sendMessage` sends a room message and `sendRedaction` a redaction. `sendEvent` sends a content of any other timeline event type, including a [custom one](custom-events.md#timeline-events). All three take a transaction ID, which makes a retry idempotent.

## Room-version-dependent operations

Certain operations, such as knocking and restricted join behavior, depend on the room version. The SDK checks supported typed room data and can reject an operation locally with `RoomUpgradeRequiredMatrixException` before sending a request. Follow the exception guidance and upgrade the room when required.

## Limitations

The SDK does not keep a local room state or message timeline. Applications that need a durable room view must build that separately and account for both sync and application-service modes. Power-level content from rooms older than room version 10 is not typed when its values use unsupported non-integer representations; see [compatibility](../compatibility.md).
