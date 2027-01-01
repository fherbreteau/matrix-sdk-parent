package io.github.fherbreteau.matrix_client.core.async;

import io.github.fherbreteau.matrix_client.core.PresenceManagement;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.presence.PresenceResponse;
import io.github.fherbreteau.matrix_client.model.presence.SetPresenceRequest;
import java.util.concurrent.CompletableFuture;

/**
 * Asynchronous view of {@link PresenceManagement}. Every operation returns without waiting for the network and gives
 * the result of the blocking form. The exceptions documented as thrown complete the returned future instead, and
 * cancelling a future cancels the request in flight.
 */
public interface AsyncPresenceManagement {

    /**
     * Retrieves the presence state visible to the authenticated user.
     *
     * @param userId user whose presence is requested
     * @return a future completed with presence state and available activity information
     * @throws NullPointerException if {@code userId} is {@code null}
     * @throws MatrixException      if the user is not found, presence is not visible, or the homeserver rejects the
     *                                  request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3presenceuseridstatus GET
     *       /_matrix/client/v3/presence/{userId}/status
     */
    CompletableFuture<PresenceResponse> getPresence(UserId userId);

    /**
     * Sets the presence state for the specified user, which must be the authenticated user.
     *
     * @param userId  authenticated user's identifier
     * @param request new presence and optional status message
     * @return a future completed once the operation is done
     * @throws NullPointerException if {@code userId} or {@code request} is {@code null}
     * @throws MatrixException      if the homeserver rejects the request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3presenceuseridstatus PUT
     *       /_matrix/client/v3/presence/{userId}/status
     */
    CompletableFuture<Void> setPresence(UserId userId, SetPresenceRequest request);
}
