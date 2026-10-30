package io.github.fherbreteau.matrix_client.core.internal.model;

import io.github.fherbreteau.matrix_client.model.account.IdServerUnbindResult;

/**
 * Response body of the operations that may unbind third-party identifiers from an identity server.
 *
 * @param idServerUnbindResult whether the homeserver unbound the identifiers from the identity server
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3accountdeactivate POST
 *       /_matrix/client/v3/account/deactivate
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3account3piddelete POST
 *       /_matrix/client/v3/account/3pid/delete
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3account3pidunbind POST
 *       /_matrix/client/v3/account/3pid/unbind
 */
public record IdServerUnbindResponse(IdServerUnbindResult idServerUnbindResult) {
}
