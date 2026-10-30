package io.github.fherbreteau.matrix_client.model.account;

import static java.util.Objects.requireNonNull;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Owner of the access token used for the request. For an application service asserting the identity of a user with the
 * {@code user_id} query parameter, this is the asserted user.
 *
 * @param deviceId the device the access token is bound to; {@code null} when no device is associated with it, as for
 *                     application services
 * @param isGuest  whether the user is a guest user; {@code null} or {@code false} for a regular user
 * @param userId   the user who owns the access token; never {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3accountwhoami GET
 *       /_matrix/client/v3/account/whoami
 */
public record WhoAmIResponse(DeviceId deviceId, Boolean isGuest, UserId userId) {

    /**
     * Creates the description of the owner of an access token.
     *
     * @param deviceId the device the access token is bound to
     * @param isGuest  whether the user is a guest user
     * @param userId   the user who owns the access token
     * @throws NullPointerException if {@code userId} is {@code null}
     */
    public WhoAmIResponse {
        requireNonNull(userId);
    }
}
