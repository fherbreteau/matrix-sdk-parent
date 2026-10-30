package io.github.fherbreteau.matrix_client.model.account;

import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;

/**
 * Request body of the deactivation of an account, after which the user can no longer log in. The endpoint uses the
 * User-Interactive Authentication API.
 *
 * @param auth     the User-Interactive Authentication data; {@code null} for the first attempt
 * @param erase    whether the content of the user should be erased as much as possible: users joining a room later see
 *                     redacted copies of the events of the account, and non-event data such as account data is deleted;
 *                     {@code null} for the specification default, {@code false}
 * @param idServer the identity server to unbind all the third-party identifiers of the user from; {@code null} to use
 *                     the identity server each identifier was bound through
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3accountdeactivate POST
 *       /_matrix/client/v3/account/deactivate
 */
public record DeactivateAccountRequest(AuthenticationData auth, Boolean erase, String idServer) {
}
