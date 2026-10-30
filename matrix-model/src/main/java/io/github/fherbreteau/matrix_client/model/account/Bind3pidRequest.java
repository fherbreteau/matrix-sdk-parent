package io.github.fherbreteau.matrix_client.model.account;

import static java.util.Objects.requireNonNull;

/**
 * Request body binding a third-party identifier, validated beforehand with an identity server, to the Matrix user ID of
 * the user through that identity server.
 *
 * @param clientSecret  the client secret of the validation session with the identity server; never {@code null}
 * @param idAccessToken an access token previously registered with the identity server; never {@code null}
 * @param idServer      the identity server to use; never {@code null}
 * @param sid           the session ID given by the identity server; never {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3account3pidbind POST
 *       /_matrix/client/v3/account/3pid/bind
 */
public record Bind3pidRequest(String clientSecret, String idAccessToken, String idServer, String sid) {

    /**
     * Creates a request binding a third-party identifier.
     *
     * @param clientSecret  the client secret of the validation session
     * @param idAccessToken the access token registered with the identity server
     * @param idServer      the identity server
     * @param sid           the session ID
     * @throws NullPointerException if any component is {@code null}
     */
    public Bind3pidRequest {
        requireNonNull(clientSecret);
        requireNonNull(idAccessToken);
        requireNonNull(idServer);
        requireNonNull(sid);
    }
}
