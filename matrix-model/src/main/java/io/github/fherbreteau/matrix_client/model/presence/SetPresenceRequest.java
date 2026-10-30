package io.github.fherbreteau.matrix_client.model.presence;

import static java.util.Objects.requireNonNull;

/**
 * Request body that sets the presence state of the authenticated user. The server updates the last activity time
 * itself.
 *
 * @param presence  the new presence state
 * @param statusMsg the status message to attach to this state; {@code null} for none
 * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3presenceuseridstatus PUT
 *       /_matrix/client/v3/presence/{userId}/status
 */
public record SetPresenceRequest(Presence presence, String statusMsg) {

    /**
     * Creates a presence update request.
     *
     * @param presence  the new presence state
     * @param statusMsg the status message to attach to this state
     * @throws NullPointerException if {@code presence} is {@code null}
     */
    public SetPresenceRequest {
        requireNonNull(presence);
    }
}
