package io.github.fherbreteau.matrix_client.model.account;

import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;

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
public enum IdServerUnbindResult implements ProtocolEnumValue {
    /** The homeserver unbound the identifiers from the identity server ({@code success}). */
    SUCCESS("success"),
    /**
     * The homeserver could not unbind the identifiers, for example because no identity server was given and it does not
     * know which one was used ({@code no-support}).
     */
    NO_SUPPORT("no-support");

    private final String wireValue;

    IdServerUnbindResult(String wireValue) {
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
