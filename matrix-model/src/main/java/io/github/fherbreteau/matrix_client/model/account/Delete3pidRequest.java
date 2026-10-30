package io.github.fherbreteau.matrix_client.model.account;

import static java.util.Objects.requireNonNull;

/**
 * Request body removing a third-party identifier from the account of the user. This may not unbind it from the identity
 * server.
 *
 * @param address  the identifier to remove; never {@code null}
 * @param idServer the identity server to unbind the identifier from; {@code null} to use the identity server it was
 *                     added through
 * @param medium   the kind of the identifier to remove; never {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3account3piddelete POST
 *       /_matrix/client/v3/account/3pid/delete
 */
public record Delete3pidRequest(String address, String idServer, ThirdPartyMedium medium) {

    /**
     * Creates a request removing a third-party identifier.
     *
     * @param address  the identifier to remove
     * @param idServer the identity server to unbind it from
     * @param medium   the kind of the identifier
     * @throws NullPointerException if {@code address} or {@code medium} is {@code null}
     */
    public Delete3pidRequest {
        requireNonNull(address);
        requireNonNull(medium);
    }
}
