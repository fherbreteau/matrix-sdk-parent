package io.github.fherbreteau.matrix_client.model.auth;

import static java.util.Objects.requireNonNull;

import java.time.Duration;

/**
 * New access token returned in exchange for a refresh token. The client must use it for the following requests: the
 * server may invalidate the old access token immediately.
 *
 * @param accessToken  the new access token; never {@code null}
 * @param expiresInMs  the lifetime of the new access token; {@code null} when the token does not expire
 * @param refreshToken the new refresh token, to use for the next refresh; {@code null} if the old refresh token can be
 *                         reused
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3refresh POST /_matrix/client/v3/refresh
 */
public record RefreshResponse(String accessToken, Duration expiresInMs, String refreshToken) {

    /**
     * Creates a refresh response.
     *
     * @param accessToken  the new access token
     * @param expiresInMs  the lifetime of the new access token
     * @param refreshToken the new refresh token
     * @throws NullPointerException if {@code accessToken} is {@code null}
     */
    public RefreshResponse {
        requireNonNull(accessToken);
    }
}
