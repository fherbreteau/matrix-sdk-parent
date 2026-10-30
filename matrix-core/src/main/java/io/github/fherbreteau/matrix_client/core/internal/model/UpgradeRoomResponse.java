package io.github.fherbreteau.matrix_client.core.internal.model;

import io.github.fherbreteau.matrix_client.model.RoomId;

/**
 * Response body of a room upgrade.
 *
 * @param replacementRoom the ID of the new room
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidupgrade POST
 *       /_matrix/client/v3/rooms/{roomId}/upgrade
 */
public record UpgradeRoomResponse(RoomId replacementRoom) {
}
