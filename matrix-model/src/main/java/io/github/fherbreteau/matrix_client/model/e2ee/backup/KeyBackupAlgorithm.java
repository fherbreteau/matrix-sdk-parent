package io.github.fherbreteau.matrix_client.model.e2ee.backup;

import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;

/**
 * Algorithm used to store room keys in a server-side key backup.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#server-side-key-backups Server-side key backups
 */
public enum KeyBackupAlgorithm implements ProtocolEnumValue {
    /**
     * Backup encrypted with a Curve25519 public key, AES-256 and HMAC-SHA-256
     * ({@code m.megolm_backup.v1.curve25519-aes-sha2}).
     *
     * @spec https://spec.matrix.org/v1.19/client-server-api/#backup-algorithm-mmegolm_backupv1curve25519-aes-sha2
     *       Backup algorithm m.megolm_backup.v1.curve25519-aes-sha2
     */
    M_MEGOLM_BACKUP_V1_CURVE25519_AES_SHA2("m.megolm_backup.v1.curve25519-aes-sha2");

    private final String wireValue;

    KeyBackupAlgorithm(String wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * Returns the exact protocol token.
     *
     * @return the protocol token
     */
    @Override
    public String wireValue() {
        return wireValue;
    }

}
