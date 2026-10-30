package io.github.fherbreteau.matrix_client.model.e2ee.backup;

import static java.util.Objects.requireNonNull;

/**
 * Response body of the storage or deletion of keys in a server-side key backup.
 *
 * @param etag  the new opaque string representing the keys stored in the backup
 * @param count the number of keys stored in the backup
 * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3room_keyskeys PUT
 *       /_matrix/client/v3/room_keys/keys
 * @spec https://spec.matrix.org/v1.19/client-server-api/#delete_matrixclientv3room_keyskeys DELETE
 *       /_matrix/client/v3/room_keys/keys
 * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3room_keyskeysroomid PUT
 *       /_matrix/client/v3/room_keys/keys/{roomId}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#delete_matrixclientv3room_keyskeysroomid DELETE
 *       /_matrix/client/v3/room_keys/keys/{roomId}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3room_keyskeysroomidsessionid PUT
 *       /_matrix/client/v3/room_keys/keys/{roomId}/{sessionId}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#delete_matrixclientv3room_keyskeysroomidsessionid DELETE
 *       /_matrix/client/v3/room_keys/keys/{roomId}/{sessionId}
 */
public record RoomKeysUpdateResponse(String etag, int count) {

    /**
     * Creates a key storage or deletion response.
     *
     * @param etag  the new opaque string representing the stored keys
     * @param count the number of keys stored in the backup
     * @throws NullPointerException if {@code etag} is {@code null}
     */
    public RoomKeysUpdateResponse {
        requireNonNull(etag);
    }
}
