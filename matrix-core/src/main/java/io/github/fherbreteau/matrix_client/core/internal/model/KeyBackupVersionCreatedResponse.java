package io.github.fherbreteau.matrix_client.core.internal.model;

/**
 * Response body of the creation of a key backup version.
 *
 * @param version the version of the new key backup
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3room_keysversion POST
 *       /_matrix/client/v3/room_keys/version
 */
public record KeyBackupVersionCreatedResponse(String version) {
}
