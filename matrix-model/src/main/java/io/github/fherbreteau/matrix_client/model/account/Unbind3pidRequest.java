package io.github.fherbreteau.matrix_client.model.account;

import static java.util.Objects.requireNonNull;

/**
 * Request body removing a third-party identifier of the user from an identity server, without removing it from the
 * homeserver.
 *
 * @param address  the identifier to unbind; never {@code null}
 * @param idServer the identity server to unbind the identifier from; {@code null} to use the identity server it was
 *                     added through
 * @param medium   the kind of the identifier to unbind; never {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3account3pidunbind POST
 *       /_matrix/client/v3/account/3pid/unbind
 */
public record Unbind3pidRequest(String address, String idServer, ThirdPartyMedium medium) {

    /**
     * Creates a request unbinding a third-party identifier.
     *
     * @param address  the identifier to unbind
     * @param idServer the identity server to unbind it from
     * @param medium   the kind of the identifier
     * @throws NullPointerException if {@code address} or {@code medium} is {@code null}
     */
    public Unbind3pidRequest {
        requireNonNull(address);
        requireNonNull(medium);
    }
}
