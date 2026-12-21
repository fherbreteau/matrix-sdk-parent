package io.github.fherbreteau.matrix_client.model.e2ee.backup;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.Map;

/**
 * Request body of the creation of a new server-side key backup version.
 *
 * @param algorithm the algorithm used to store the keys in the backup
 * @param authData  the algorithm-dependent data, as a raw JSON object; for
 *                      {@link KeyBackupAlgorithm#M_MEGOLM_BACKUP_V1_CURVE25519_AES_SHA2}, it holds the
 *                      {@code public_key} of the backup and its {@code signatures}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3room_keysversion POST
 *       /_matrix/client/v3/room_keys/version
 * @spec https://spec.matrix.org/v1.19/client-server-api/#backup-algorithm-mmegolm_backupv1curve25519-aes-sha2 Backup
 *       algorithm m.megolm_backup.v1.curve25519-aes-sha2
 */
public record CreateKeyBackupVersionRequest(KeyBackupAlgorithm algorithm, Map<String, Object> authData) {

    /**
     * Creates a backup version creation request.
     *
     * @param algorithm the algorithm used to store the keys
     * @param authData  the algorithm-dependent data
     * @throws NullPointerException if {@code algorithm} or {@code authData} is {@code null}
     */
    public CreateKeyBackupVersionRequest {
        authData = ModelValues.immutableValue(authData);

        requireNonNull(algorithm);
        requireNonNull(authData);
    }
}
