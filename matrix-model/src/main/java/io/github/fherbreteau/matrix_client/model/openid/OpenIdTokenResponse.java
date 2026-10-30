package io.github.fherbreteau.matrix_client.model.openid;

import static java.util.Objects.requireNonNull;

import java.time.Duration;

/**
 * OpenID token that the user gives to a third-party service, which exchanges it with the homeserver through the
 * federation API to verify the identity of the user. The token is only valid for that exchange: it cannot be used as an
 * access token of the Client-Server API.
 * <p>
 * The structure follows the token response of OpenID Connect 1.0, with the server name of the homeserver instead of an
 * {@code id_token}.
 *
 * @param accessToken      the token the third-party service uses to verify the identity of the user; never {@code null}
 * @param expiresIn        the time before the token expires (given in seconds); never {@code null}
 * @param matrixServerName the homeserver domain the third-party service must contact to verify the token; never
 *                             {@code null}
 * @param tokenType        the token type, always {@code Bearer}; never {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3useruseridopenidrequest_token POST
 *       /_matrix/client/v3/user/{userId}/openid/request_token
 */
public record OpenIdTokenResponse(String accessToken, Duration expiresIn, String matrixServerName, String tokenType) {

    /**
     * Creates an OpenID token response.
     *
     * @param accessToken      the OpenID access token
     * @param expiresIn        the time before the token expires
     * @param matrixServerName the homeserver domain
     * @param tokenType        the token type
     * @throws NullPointerException if any component is {@code null}
     */
    public OpenIdTokenResponse {
        requireNonNull(accessToken);
        requireNonNull(expiresIn);
        requireNonNull(matrixServerName);
        requireNonNull(tokenType);
    }
}
