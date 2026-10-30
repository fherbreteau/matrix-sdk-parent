package io.github.fherbreteau.matrix_client.core.internal.model;

/**
 * Request and response body of the suspension status of an account.
 *
 * @param suspended whether the account is suspended
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1adminsuspenduserid GET
 *       /_matrix/client/v1/admin/suspend/{userId}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv1adminsuspenduserid PUT
 *       /_matrix/client/v1/admin/suspend/{userId}
 */
public record SuspendedBody(boolean suspended) {
}
