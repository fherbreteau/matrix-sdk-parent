package io.github.fherbreteau.matrix_client.core.internal.model;

/**
 * Request and response body of the lock status of an account.
 *
 * @param locked whether the account is locked
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1adminlockuserid GET
 *       /_matrix/client/v1/admin/lock/{userId}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv1adminlockuserid PUT
 *       /_matrix/client/v1/admin/lock/{userId}
 */
public record LockedBody(boolean locked) {
}
