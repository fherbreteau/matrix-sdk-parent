package io.github.fherbreteau.matrix_client.model.e2ee.backup;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.Map;

/**
 * Response body describing a server-side key backup version: the latest one, or a given one.
 *
 * @param algorithm the algorithm used to store the keys in the backup
 * @param authData  the algorithm-dependent data, as a raw JSON object
 * @param count     the number of keys stored in the backup
 * @param etag      an opaque string representing the keys stored in the backup; when it differs from the value received
 *                      after the last key storage request of the client, another client modified the backup
 * @param version   the backup version
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3room_keysversion GET
 *       /_matrix/client/v3/room_keys/version
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3room_keysversionversion GET
 *       /_matrix/client/v3/room_keys/version/{version}
 */
public record KeyBackupVersionResponse(KeyBackupAlgorithm algorithm, Map<String, Object> authData, int count,
        String etag, String version) {

    /**
     * Creates the description of a backup version.
     *
     * @param algorithm the algorithm used to store the keys
     * @param authData  the algorithm-dependent data
     * @param count     the number of keys stored in the backup
     * @param etag      the opaque string representing the stored keys
     * @param version   the backup version
     * @throws NullPointerException if {@code algorithm}, {@code authData}, {@code etag} or {@code version} is
     *                                  {@code null}
     */
    public KeyBackupVersionResponse {
        authData = ModelValues.immutableValue(authData);

        requireNonNull(algorithm);
        requireNonNull(authData);
        requireNonNull(etag);
        requireNonNull(version);
    }
}
