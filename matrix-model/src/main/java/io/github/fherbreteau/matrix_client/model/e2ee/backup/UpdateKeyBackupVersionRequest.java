package io.github.fherbreteau.matrix_client.model.e2ee.backup;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.Map;

/**
 * Request body of the update of an existing server-side key backup version. Only {@code authData} can be modified.
 *
 * @param algorithm the algorithm used to store the keys; must be the algorithm currently used by the backup
 * @param authData  the new algorithm-dependent data, as a raw JSON object
 * @param version   the backup version; must match the version of the request path. {@code null} when absent.
 * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3room_keysversionversion PUT
 *       /_matrix/client/v3/room_keys/version/{version}
 */
public record UpdateKeyBackupVersionRequest(KeyBackupAlgorithm algorithm, Map<String, Object> authData,
        String version) {

    /**
     * Creates a backup version update request.
     *
     * @param algorithm the algorithm used to store the keys
     * @param authData  the new algorithm-dependent data
     * @param version   the backup version, or {@code null}
     * @throws NullPointerException if {@code algorithm} or {@code authData} is {@code null}
     */
    public UpdateKeyBackupVersionRequest {
        authData = ModelValues.immutableValue(authData);

        requireNonNull(algorithm);
        requireNonNull(authData);
    }
}
