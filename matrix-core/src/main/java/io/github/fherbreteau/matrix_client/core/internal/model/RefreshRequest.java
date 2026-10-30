package io.github.fherbreteau.matrix_client.core.internal.model;

import static java.util.Objects.requireNonNull;

/**
 * Request body of the endpoint that exchanges a refresh token for a new access token. The old refresh token is revoked
 * as soon as the new access token or the new refresh token is used.
 *
 * @param refreshToken the refresh token returned by the login or by the previous refresh
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3refresh POST /_matrix/client/v3/refresh
 */
public record RefreshRequest(String refreshToken) {

    /**
     * Creates a refresh request.
     *
     * @param refreshToken the refresh token
     * @throws NullPointerException if {@code refreshToken} is {@code null}
     */
    public RefreshRequest {
        requireNonNull(refreshToken);
    }
}