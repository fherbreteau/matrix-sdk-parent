package io.github.fherbreteau.matrix_client.model.account;

/**
 * Result of the unbinding of third-party identifiers from an identity server, done by the homeserver when an account is
 * deactivated or a third-party identifier is removed or unbound.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3accountdeactivate POST
 *       /_matrix/client/v3/account/deactivate
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3account3piddelete POST
 *       /_matrix/client/v3/account/3pid/delete
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3account3pidunbind POST
 *       /_matrix/client/v3/account/3pid/unbind
 */
public enum IdServerUnbindResult {
    /** The homeserver unbound the identifiers from the identity server ({@code success}). */
    SUCCESS,
    /**
     * The homeserver could not unbind the identifiers, for example because no identity server was given and it does not
     * know which one was used ({@code no-support}).
     */
    NO_SUPPORT
}
