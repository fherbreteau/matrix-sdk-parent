package io.github.fherbreteau.matrix_client.core.internal.model;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.RoomKeyBackup;

/**
 * Request and response body of the room keys stored in a key backup, for every room.
 *
 * @param rooms the backed up keys, by room
 * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3room_keyskeys PUT
 *       /_matrix/client/v3/room_keys/keys
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3room_keyskeys GET
 *       /_matrix/client/v3/room_keys/keys
 */
public record RoomKeysBody(Map<RoomId, RoomKeyBackup> rooms) {
}
