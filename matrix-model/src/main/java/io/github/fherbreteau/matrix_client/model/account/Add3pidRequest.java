package io.github.fherbreteau.matrix_client.model.account;

import static java.util.Objects.requireNonNull;

import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;

/**
 * Request body adding a third-party identifier, validated beforehand with a {@code requestToken} endpoint of the
 * homeserver, to the account of the user. The endpoint uses the User-Interactive Authentication API, so it cannot be
 * used with an access token obtained through the OAuth 2.0 API.
 *
 * @param auth         the User-Interactive Authentication data; {@code null} for the first attempt
 * @param clientSecret the client secret of the validation session with the homeserver; never {@code null}
 * @param sid          the session ID returned by the homeserver when the validation token was requested; never
 *                         {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3account3pidadd POST
 *       /_matrix/client/v3/account/3pid/add
 */
public record Add3pidRequest(AuthenticationData auth, String clientSecret, String sid) {

    /**
     * Creates a request adding a third-party identifier.
     *
     * @param auth         the User-Interactive Authentication data
     * @param clientSecret the client secret of the validation session
     * @param sid          the session ID
     * @throws NullPointerException if {@code clientSecret} or {@code sid} is {@code null}
     */
    public Add3pidRequest {
        requireNonNull(clientSecret);
        requireNonNull(sid);
    }
}
