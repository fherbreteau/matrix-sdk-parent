package io.github.fherbreteau.matrix_client.model.account;

import static java.util.Objects.requireNonNull;

import java.time.Duration;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Account created by a successful registration and, unless the login was inhibited, the session opened for it.
 *
 * @param accessToken  the access token of the new session; {@code null} when the request set {@code inhibit_login} to
 *                         {@code true}
 * @param deviceId     the ID of the device of the new session; {@code null} when the request set {@code inhibit_login}
 *                         to {@code true}
 * @param expiresInMs  the lifetime of the access token; {@code null} when the token does not expire or when the login
 *                         was inhibited
 * @param homeServer   the server name of the homeserver ({@code home_server}). Deprecated by the specification: extract
 *                         the server name from {@code userId} instead.
 * @param refreshToken the token to obtain a new access token with {@code POST /refresh}; {@code null} if the server
 *                         does not issue refresh tokens, the client did not ask for one, or the login was inhibited
 * @param userId       the fully qualified user ID of the registered account, whose localpart may differ from the
 *                         requested username; never {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3register POST /_matrix/client/v3/register
 */
public record RegisterResponse(String accessToken, DeviceId deviceId, Duration expiresInMs, String homeServer,
        String refreshToken, UserId userId) {

    /**
     * Creates a registration response.
     *
     * @param accessToken  the access token of the new session
     * @param deviceId     the ID of the device of the new session
     * @param expiresInMs  the lifetime of the access token
     * @param homeServer   the server name of the homeserver
     * @param refreshToken the refresh token
     * @param userId       the user ID of the registered account
     * @throws NullPointerException if {@code userId} is {@code null}
     */
    public RegisterResponse {
        requireNonNull(userId);
    }
}
