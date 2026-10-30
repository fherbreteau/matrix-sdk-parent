package io.github.fherbreteau.matrix_client.model.presence;

import static java.util.Objects.requireNonNull;

import java.time.Duration;

/**
 * Presence state of a user, as returned by the homeserver.
 *
 * @param presence        the presence state of the user
 * @param lastActiveAgo   the time elapsed since the user last performed an action; {@code null} if unknown
 * @param statusMsg       the status message set by the user; {@code null} if none is set
 * @param currentlyActive whether the user is currently active; {@code null} if unknown
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3presenceuseridstatus GET
 *       /_matrix/client/v3/presence/{userId}/status
 */
public record PresenceResponse(Presence presence, Duration lastActiveAgo, String statusMsg, Boolean currentlyActive) {

    /**
     * Creates a presence state.
     *
     * @param presence        the presence state of the user
     * @param lastActiveAgo   the time elapsed since the user last performed an action
     * @param statusMsg       the status message set by the user
     * @param currentlyActive whether the user is currently active
     * @throws NullPointerException if {@code presence} is {@code null}
     */
    public PresenceResponse {
        requireNonNull(presence);
    }
}
