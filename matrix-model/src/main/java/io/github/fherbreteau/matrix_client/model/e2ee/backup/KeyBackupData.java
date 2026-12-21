package io.github.fherbreteau.matrix_client.model.e2ee.backup;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.Map;

/**
 * Backed-up key of one Megolm session. It is the request body of the storage of a single key, the response body of its
 * retrieval, and the value of the {@code sessions} map of a {@link RoomKeyBackup}.
 *
 * @param firstMessageIndex the index of the first message of the session that the key can decrypt
 * @param forwardedCount    the number of times the key has been forwarded between devices via key sharing
 * @param isVerified        whether the device backing up the key verified the device the key comes from
 * @param sessionData       the algorithm-dependent data, as a raw JSON object; for
 *                              {@link KeyBackupAlgorithm#M_MEGOLM_BACKUP_V1_CURVE25519_AES_SHA2}, it holds the
 *                              {@code ephemeral}, {@code ciphertext} and {@code mac} fields
 * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3room_keyskeysroomidsessionid PUT
 *       /_matrix/client/v3/room_keys/keys/{roomId}/{sessionId}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3room_keyskeysroomidsessionid GET
 *       /_matrix/client/v3/room_keys/keys/{roomId}/{sessionId}
 */
public record KeyBackupData(int firstMessageIndex, int forwardedCount, boolean isVerified,
        Map<String, Object> sessionData) {

    /**
     * Creates the backed-up key of a session.
     *
     * @param firstMessageIndex the index of the first message the key can decrypt
     * @param forwardedCount    the number of times the key has been forwarded
     * @param isVerified        whether the device backing up the key verified its origin device
     * @param sessionData       the algorithm-dependent data
     * @throws NullPointerException if {@code sessionData} is {@code null}
     */
    public KeyBackupData {
        sessionData = ModelValues.immutableValue(sessionData);

        requireNonNull(sessionData);
    }
}
