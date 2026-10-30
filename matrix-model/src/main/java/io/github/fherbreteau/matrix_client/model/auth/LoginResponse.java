package io.github.fherbreteau.matrix_client.model.auth;

import static java.util.Objects.requireNonNull;

import java.time.Duration;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.discovery.ServerDiscoveryInformation;

/**
 * Session returned by a successful login: the access token and the identity of the logged-in user and device.
 *
 * @param accessToken  the access token to authenticate the following requests
 * @param userId       the fully qualified user ID of the logged-in user
 * @param refreshToken the token to obtain a new access token with {@code POST /refresh}; {@code null} if the server
 *                         does not issue refresh tokens or the client did not ask for one
 * @param expiresInMs  the lifetime of the access token; {@code null} when the token does not expire
 * @param deviceId     the ID of the device the access token is bound to
 * @param homeServer   the server name of the homeserver. Deprecated by the specification: extract the server name from
 *                         {@code userId} instead.
 * @param wellKnown    the discovery information the client should use from now on, overriding the information obtained
 *                         before login; {@code null} if the server does not provide any
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3login POST /_matrix/client/v3/login
 */
public record LoginResponse(String accessToken, UserId userId, String refreshToken, Duration expiresInMs,
        DeviceId deviceId, String homeServer, ServerDiscoveryInformation wellKnown) {

    /**
     * Creates a login session.
     *
     * @param accessToken  the access token
     * @param userId       the logged-in user
     * @param refreshToken the refresh token, or {@code null}
     * @param expiresInMs  the lifetime of the access token, or {@code null}
     * @param deviceId     the device the access token is bound to
     * @param homeServer   the server name of the homeserver, or {@code null}
     * @param wellKnown    the discovery information to use from now on, or {@code null}
     * @throws NullPointerException if {@code accessToken}, {@code userId} or {@code deviceId} is {@code null}
     */
    public LoginResponse {
        requireNonNull(accessToken);
        requireNonNull(userId);
        requireNonNull(deviceId);
    }
}
