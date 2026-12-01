package io.github.fherbreteau.matrix_client.core;

import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.exception.RateLimitMatrixException;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.presence.PresenceResponse;
import io.github.fherbreteau.matrix_client.model.presence.SetPresenceRequest;

/**
 * Reads and updates users' presence information.
 *
 * <p>
 * Operations require an access token. Homeserver and transport failures are reported as {@link MatrixException};
 * forbidden and not-found responses retain their Matrix error codes, and rate-limited responses use
 * {@link RateLimitMatrixException}.
 */
public interface PresenceManagement {

    /**
     * Retrieves the presence state visible to the authenticated user.
     *
     * @param userId user whose presence is requested
     * @return presence state and available activity information
     * @throws NullPointerException if {@code userId} is {@code null}
     * @throws MatrixException      if the user is not found, presence is not visible, or the homeserver rejects the
     *                                  request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3presenceuseridstatus GET
     *       /_matrix/client/v3/presence/{userId}/status
     */
    PresenceResponse getPresence(UserId userId);

    /**
     * Sets the presence state for the specified user, which must be the authenticated user.
     *
     * @param userId  authenticated user's identifier
     * @param request new presence and optional status message
     * @throws NullPointerException if {@code userId} or {@code request} is {@code null}
     * @throws MatrixException      if the homeserver rejects the request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3presenceuseridstatus PUT
     *       /_matrix/client/v3/presence/{userId}/status
     */
    void setPresence(UserId userId, SetPresenceRequest request);
}
