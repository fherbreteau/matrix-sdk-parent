package io.github.fherbreteau.matrix_client.model.e2ee.backup;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.Map;

/**
 * Backed-up keys of one room. It is the request body of the storage of the keys of a room, the response body of their
 * retrieval, and the value of the {@code rooms} map of the requests and responses covering every room.
 *
 * @param sessions the backed-up keys, mapped from Megolm session ID; empty when the backup holds no key for the room
 * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3room_keyskeysroomid PUT
 *       /_matrix/client/v3/room_keys/keys/{roomId}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3room_keyskeysroomid GET
 *       /_matrix/client/v3/room_keys/keys/{roomId}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3room_keyskeys PUT
 *       /_matrix/client/v3/room_keys/keys
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3room_keyskeys GET
 *       /_matrix/client/v3/room_keys/keys
 */
public record RoomKeyBackup(Map<String, KeyBackupData> sessions) {

    /**
     * Creates the backed-up keys of a room.
     *
     * @param sessions the backed-up keys, mapped from session ID
     * @throws NullPointerException if {@code sessions} is {@code null}
     */
    public RoomKeyBackup {
        sessions = ModelValues.immutableValue(sessions);

        requireNonNull(sessions);
    }
}
